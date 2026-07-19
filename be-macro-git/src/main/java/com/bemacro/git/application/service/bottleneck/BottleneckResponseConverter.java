package com.bemacro.git.application.service.bottleneck;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.input.BottleneckMetricPort;
import com.bemacro.bottleneck.application.dto.widget.FormulaDisplayData;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import com.bemacro.exception.MessageResolver;
import com.bemacro.git.application.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Converts BottleneckResultDto (from core persistence) to BottleneckResponse (for API).
 * This is the single place for DTO conversion logic.
 * Includes affected items for each bottleneck.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BottleneckResponseConverter {

    private final MessageResolver messageResolver;
    private final List<BottleneckMetricPort> metricPorts;

    /**
     * Builds API response from standard-format DTOs (from core persistence).
     * Does not include affected items (use convert with context for that).
     */
    public BottleneckResponse convert(List<BottleneckResultDto> dtos) {
        return convert(dtos, null, null, null);
    }

    /**
     * Builds API response with affected items.
     *
     * @param dtos The bottleneck results from storage
     * @param contextId The analysis ID for fetching affected items
     * @param rangeStart Date range start for affected items query
     * @param rangeEnd Date range end for affected items query
     */
    public BottleneckResponse convert(List<BottleneckResultDto> dtos, UUID contextId, Instant rangeStart, Instant rangeEnd) {
        if (CollectionUtils.isEmpty(dtos)) {
            return BottleneckResponse.builder()
                    .summary(BottleneckSummary.empty())
                    .prBottlenecks(List.of())
                    .commitBottlenecks(List.of())
                    .okStatuses(List.of())
                    .prCategories(buildCategoryGroups(List.of(), true))
                    .commitCategories(buildCategoryGroups(List.of(), false))
                    .build();
        }

        boolean includeAffectedItems = Objects.nonNull(contextId) && Objects.nonNull(rangeStart) && Objects.nonNull(rangeEnd);
        BottleneckMetricPort metricPort = includeAffectedItems ? findMetricPort("DEVELOPMENT") : null;

        List<BottleneckItem> prItems = new ArrayList<>();
        List<BottleneckItem> commitItems = new ArrayList<>();

        for (BottleneckResultDto dto : dtos) {
            List<AffectedItem> affectedItems = null;
            if (includeAffectedItems && Objects.nonNull(metricPort)) {
                affectedItems = fetchAffectedItems(metricPort, contextId, dto.getRuleCode(), rangeStart, rangeEnd);
            }

            BottleneckItem item = toBottleneckItem(dto, affectedItems);
            if ("PR".equals(dto.getSubjectType())) {
                prItems.add(item);
            } else {
                commitItems.add(item);
            }
        }

        // Sort by severity
        prItems.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));
        commitItems.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

        // Build OK statuses
        List<OkStatus> okStatuses = buildOkStatuses(prItems, commitItems);

        // Calculate summary
        BottleneckSummary summary = calculateSummary(prItems, commitItems, okStatuses);

        // Build category groups
        Map<String, CategoryBottleneckGroup> prCategories = buildCategoryGroups(prItems, true);
        Map<String, CategoryBottleneckGroup> commitCategories = buildCategoryGroups(commitItems, false);

        return BottleneckResponse.builder()
                .summary(summary)
                .prBottlenecks(prItems)
                .commitBottlenecks(commitItems)
                .okStatuses(okStatuses)
                .prCategories(prCategories)
                .commitCategories(commitCategories)
                .build();
    }

    private BottleneckMetricPort findMetricPort(String contextType) {
        return metricPorts.stream()
                .filter(p -> contextType.equals(p.getContextType()))
                .findFirst()
                .orElse(null);
    }

    private List<AffectedItem> fetchAffectedItems(BottleneckMetricPort port, UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd) {
        List<AffectedItemDto> items = port.getAffectedItems(contextId, ruleCode, rangeStart, rangeEnd);
        return items.stream()
                .map(this::toAffectedItem)
                .toList();
    }

    private AffectedItem toAffectedItem(AffectedItemDto dto) {
        return AffectedItem.builder()
                .id(dto.getId())
                .title(dto.getDisplayName())
                .url(dto.getUrl())
                .author(Objects.nonNull(dto.getMetadata()) ? (String) dto.getMetadata().get("author") : null)
                .date(Objects.nonNull(dto.getMetadata()) ? parseInstant(dto.getMetadata().get("date")) : null)
                .state(Objects.nonNull(dto.getMetadata()) ? (String) dto.getMetadata().get("state") : null)
                .build();
    }

    private Instant parseInstant(Object value) {
        if (Objects.isNull(value)) return null;
        if (value instanceof Instant instant) return instant;
        if (value instanceof String str) {
            try {
                return Instant.parse(str);
            } catch (java.time.format.DateTimeParseException e) {
                return null;
            }
        }
        return null;
    }

    private BottleneckItem toBottleneckItem(BottleneckResultDto dto, List<AffectedItem> affectedItems) {
        BottleneckType type;
        try {
            type = BottleneckType.valueOf(dto.getRuleCode());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown bottleneck type: {}", dto.getRuleCode());
            type = BottleneckType.SLOW_PICKUP; // fallback
        }

        Severity severity;
        try {
            severity = Severity.valueOf(dto.getSeverity());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown severity: {}", dto.getSeverity());
            severity = Severity.INFO; // fallback
        }

        String title = messageResolver.resolve(type.getTitleKey(), type.name());
        String suggestedAction = messageResolver.resolve("bottleneck." + type.name() + ".suggestedAction", "", java.util.Locale.getDefault());

        // Build formula from payload
        FormulaDisplayData formula = buildFormula(dto.getRuleCode(), dto.getPayload());

        return BottleneckItem.builder()
                .type(type)
                .category(type.getCategory())
                .severity(severity)
                .title(title)
                .description(dto.getRootCauseMessage())
                .suggestedAction(suggestedAction.isEmpty() ? null : suggestedAction)
                .formula(formula)
                .affectedCount(dto.getAffectedCount())
                .subjectType(dto.getSubjectType())
                .affectedItems(affectedItems)
                .build();
    }

    /**
     * Builds formula display data from rule code and payload.
     * Extracts threshold and actual values from the payload map.
     */
    private FormulaDisplayData buildFormula(String ruleCode, Map<String, Object> payload) {
        if (MapUtils.isEmpty(payload)) {
            return null;
        }

        // Get metric info based on rule code
        RuleMetricInfo metricInfo = RULE_METRIC_INFO.get(ruleCode);
        if (Objects.isNull(metricInfo)) {
            return null;
        }

        // Extract threshold from payload
        Double threshold = extractDouble(payload, "threshold");
        if (Objects.isNull(threshold)) {
            return null;
        }

        // Extract actual value from payload (use the metric-specific key)
        Double actualValue = extractDouble(payload, metricInfo.actualValueKey);
        if (Objects.isNull(actualValue)) {
            actualValue = 0.0;
        }

        return FormulaDisplayData.builder()
                .metricType(metricInfo.metricType)
                .metricDisplayName(metricInfo.displayName)
                .operator(metricInfo.operator)
                .threshold(threshold)
                .actualValue(actualValue)
                .formattedFormula(String.format("%s %s %.0f", metricInfo.metricType, metricInfo.operator, threshold))
                .humanReadable(String.format("%s %s %.0f %s", metricInfo.displayName, metricInfo.operator, threshold, metricInfo.unit))
                .unit(metricInfo.unit)
                .triggered(true)
                .build();
    }

    private Double extractDouble(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (Objects.isNull(value)) return null;
        if (value instanceof Number number) return number.doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Metric information for each rule code */
    private record RuleMetricInfo(String metricType, String displayName, String operator, String unit, String actualValueKey) {}

    private static final Map<String, RuleMetricInfo> RULE_METRIC_INFO = Map.ofEntries(
            // PR Bottlenecks
            Map.entry("SLOW_PICKUP", new RuleMetricInfo("pickupTimeHours", "Pickup Time", ">", "hours", "maxWaitHours")),
            Map.entry("LONG_REVIEW", new RuleMetricInfo("reviewTimeHours", "Review Time", ">", "hours", "maxMergeHours")),
            Map.entry("OVERSIZED_PR", new RuleMetricInfo("linesChanged", "Lines Changed", ">", "lines", "maxLines")),
            Map.entry("PING_PONG", new RuleMetricInfo("reviewRounds", "Review Rounds", ">=", "rounds", "maxRounds")),
            Map.entry("STALE_PR", new RuleMetricInfo("inactiveDays", "Inactive Days", ">=", "days", "maxDaysInactive")),
            // PR Quality
            Map.entry("TOO_MANY_FILES", new RuleMetricInfo("filesChanged", "Files Changed", ">=", "files", "maxFiles")),
            Map.entry("SELF_MERGE", new RuleMetricInfo("selfMergeCount", "Self Merges", ">", "PRs", "affectedCount")),
            Map.entry("NO_REVIEWER", new RuleMetricInfo("noReviewerCount", "No Reviewer", ">", "PRs", "affectedCount")),
            Map.entry("SINGLE_REVIEWER", new RuleMetricInfo("singleReviewerCount", "Single Reviewer", ">", "PRs", "affectedCount")),
            // Commit Bottlenecks
            Map.entry("LARGE_COMMITS", new RuleMetricInfo("commitLines", "Commit Lines", ">=", "lines", "maxLines")),
            Map.entry("HOT_FILES", new RuleMetricInfo("fileChanges", "File Changes", ">=", "changes", "maxChanges")),
            Map.entry("POOR_COMMIT_MSG", new RuleMetricInfo("messageLength", "Message Length", "<", "chars", "shortestMessage")),
            // Developer Wellbeing
            Map.entry("AFTER_HOURS", new RuleMetricInfo("afterHoursPercent", "After Hours", ">=", "%", "afterHoursPercent")),
            Map.entry("WEEKEND_WORK", new RuleMetricInfo("weekendPercent", "Weekend Work", ">=", "%", "weekendPercent"))
    );

    /**
     * Builds category groups from bottleneck items.
     * Groups items by their category and creates summary info for each group.
     */
    private Map<String, CategoryBottleneckGroup> buildCategoryGroups(List<BottleneckItem> items, boolean isPr) {
        Map<String, CategoryBottleneckGroup> groups = new LinkedHashMap<>();

        // Determine which categories to include
        List<BottleneckCategory> categories = isPr
                ? List.of(BottleneckCategory.PR_HEALTH, BottleneckCategory.REVIEW_QUALITY, BottleneckCategory.TEAM_COLLABORATION)
                : List.of(BottleneckCategory.CODE_QUALITY, BottleneckCategory.DEVELOPER_WELLBEING, BottleneckCategory.KNOWLEDGE_DISTRIBUTION);

        // Group items by category
        Map<BottleneckCategory, List<BottleneckItem>> groupedItems = items.stream()
                .filter(item -> Objects.nonNull(item.getCategory()))
                .collect(Collectors.groupingBy(BottleneckItem::getCategory));

        // Build groups for each category (including empty ones)
        for (BottleneckCategory category : categories) {
            List<BottleneckItem> categoryItems = groupedItems.getOrDefault(category, List.of());
            CategoryBottleneckGroup group = categoryItems.isEmpty()
                    ? CategoryBottleneckGroup.empty(category)
                    : CategoryBottleneckGroup.fromBottlenecks(category, categoryItems);
            groups.put(category.getCode(), group);
        }

        return groups;
    }

    private List<OkStatus> buildOkStatuses(List<BottleneckItem> prBottlenecks, List<BottleneckItem> commitBottlenecks) {
        List<OkStatus> okStatuses = new ArrayList<>();

        // Check PR bottleneck types
        Set<BottleneckType> detectedPrTypes = prBottlenecks.stream()
                .map(BottleneckItem::getType)
                .collect(Collectors.toSet());

        for (BottleneckType type : BottleneckType.values()) {
            if (type.isPrBottleneck() && !detectedPrTypes.contains(type)) {
                String baseTitle = messageResolver.resolve(type.getTitleKey(), type.name());
                String description = messageResolver.resolve(type.getDescriptionKey(), "");
                okStatuses.add(OkStatus.builder()
                        .type(type)
                        .title("No " + baseTitle + " detected")
                        .description(description.isEmpty() ? null : description)
                        .build());
            }
        }

        // Check Commit bottleneck types
        Set<BottleneckType> detectedCommitTypes = commitBottlenecks.stream()
                .map(BottleneckItem::getType)
                .collect(Collectors.toSet());

        for (BottleneckType type : BottleneckType.values()) {
            if (type.isCommitBottleneck() && !detectedCommitTypes.contains(type)) {
                String baseTitle = messageResolver.resolve(type.getTitleKey(), type.name());
                String description = messageResolver.resolve(type.getDescriptionKey(), "");
                okStatuses.add(OkStatus.builder()
                        .type(type)
                        .title("No " + baseTitle + " detected")
                        .description(description.isEmpty() ? null : description)
                        .build());
            }
        }

        return okStatuses;
    }

    private BottleneckSummary calculateSummary(
            List<BottleneckItem> prBottlenecks,
            List<BottleneckItem> commitBottlenecks,
            List<OkStatus> okStatuses) {

        List<BottleneckItem> allBottlenecks = new ArrayList<>();
        allBottlenecks.addAll(prBottlenecks);
        allBottlenecks.addAll(commitBottlenecks);

        int criticalCount = (int) allBottlenecks.stream()
                .filter(b -> b.getSeverity() == Severity.CRITICAL)
                .count();
        int warningCount = (int) allBottlenecks.stream()
                .filter(b -> b.getSeverity() == Severity.WARNING)
                .count();
        int infoCount = (int) allBottlenecks.stream()
                .filter(b -> b.getSeverity() == Severity.INFO)
                .count();

        return BottleneckSummary.builder()
                .criticalCount(criticalCount)
                .warningCount(warningCount)
                .infoCount(infoCount)
                .okCount(okStatuses.size())
                .build();
    }
}
