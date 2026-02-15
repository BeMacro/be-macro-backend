package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckType;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Git module's implementation of BottleneckWidgetDataPort.
 * Provides bottleneck data to the reusable widget providers.
 */
@Component
@RequiredArgsConstructor
public class GitBottleneckWidgetDataAdapter implements BottleneckWidgetDataPort {

    private final BottleneckDetectionResultRepository resultRepository;
    private final GitBottleneckDefinitionProvider definitionProvider;
    private final GitBottleneckMetricAdapter metricAdapter;

    @Override
    public String getContextType() {
        return "DEVELOPMENT";
    }

    @Override
    public List<BottleneckResultDto> getResults(UUID contextId, LocalDate startDate, LocalDate endDate) {
        Instant start = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        return resultRepository.findByDevelopmentAnalysisIdAndDateRange(contextId, start, end)
            .stream()
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<BottleneckResultDto> getPreviousPeriodResults(UUID contextId, LocalDate startDate, LocalDate endDate) {
        // Calculate previous period with same duration
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        LocalDate prevEnd = startDate.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(days);

        return getResults(contextId, prevStart, prevEnd);
    }

    @Override
    public int getTotalBottleneckTypes() {
        return BottleneckType.values().length;
    }

    @Override
    public List<BottleneckTypeDefinitionDto> getTypeDefinitions() {
        return definitionProvider.getDefinitions(Locale.getDefault());
    }

    @Override
    public Optional<AtomicRuleDefinition> getRuleDefinition(String ruleCode) {
        // Try to find the BottleneckType and build a definition from it
        try {
            BottleneckType type = BottleneckType.valueOf(ruleCode);
            return Optional.of(buildRuleDefinition(type));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, String typeCode, LocalDate startDate, LocalDate endDate) {
        // Delegate to GitBottleneckMetricAdapter which queries live data
        // instead of relying on stored subjectId (which may be null for aggregated results)
        Instant start = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return metricAdapter.getAffectedItems(contextId, typeCode, start, end);
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumnsForAffectedItems(String subjectType, String ruleCode) {
        List<TableWidgetData.ColumnDef> columns = new ArrayList<>();

        if ("PR".equals(subjectType)) {
            // PR columns: Number (clickable), Title, Author, Created, State
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("PR")
                .dataIndex("number")
                .key("number")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Title")
                .dataIndex("name")
                .key("name")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Author")
                .dataIndex("author")
                .key("author")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Created")
                .dataIndex("createdAt")
                .key("createdAt")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("State")
                .dataIndex("state")
                .key("state")
                .sorter(true)
                .build());
        } else if ("COMMIT".equals(subjectType)) {
            // Commit columns: SHA (clickable), Message, Author, Date
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("SHA")
                .dataIndex("sha")
                .key("sha")
                .sorter(false)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Message")
                .dataIndex("name")
                .key("name")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Author")
                .dataIndex("author")
                .key("author")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Date")
                .dataIndex("committedAt")
                .key("committedAt")
                .sorter(true)
                .build());
        } else if ("FILE".equals(subjectType)) {
            // File columns: Name, Changes, Last Commit SHA, Last Commit Date
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("File")
                .dataIndex("name")
                .key("name")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Changes")
                .dataIndex("changeCount")
                .key("changeCount")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Last Commit")
                .dataIndex("sha")
                .key("sha")
                .sorter(false)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Last Changed")
                .dataIndex("date")
                .key("date")
                .sorter(true)
                .build());
        } else {
            // Default columns for unknown types
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Name")
                .dataIndex("name")
                .key("name")
                .sorter(true)
                .build());
            columns.add(TableWidgetData.ColumnDef.builder()
                .title("Type")
                .dataIndex("type")
                .key("type")
                .sorter(true)
                .build());
        }

        return columns;
    }

    private BottleneckResultDto toDto(BottleneckDetectionResult r) {
        return BottleneckResultDto.builder()
            .contextId(r.getDevelopmentAnalysisId())
            .ruleCode(r.getRuleCode())
            .severity(r.getSeverity())
            .rootCauseMessage(r.getRootCauseMessage())
            .subjectType(r.getSubjectType())
            .subjectId(r.getSubjectId())
            .affectedCount(r.getAffectedCount())
            .payload(r.getPayload())
            .detectedAt(r.getDetectedAt())
            .dateRangeStart(r.getDateRangeStart())
            .dateRangeEnd(r.getDateRangeEnd())
            .build();
    }

    private AtomicRuleDefinition buildRuleDefinition(BottleneckType type) {
        // Build a basic rule definition from BottleneckType
        // In a full implementation, this would come from the rule management system
        return AtomicRuleDefinition.builder()
            .code(type.name())
            .name(type.name().replace("_", " "))
            .metricType(type.name().toLowerCase())
            .defaultOperator(com.bemacro.bottleneck.domain.valueobject.Operator.GREATER_THAN)
            .defaultValue(1.0) // Placeholder
            .build();
    }
}
