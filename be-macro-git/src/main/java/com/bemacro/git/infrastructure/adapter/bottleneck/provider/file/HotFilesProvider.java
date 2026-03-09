package com.bemacro.git.infrastructure.adapter.bottleneck.provider.file;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Provider for HOT_FILES bottleneck affected items.
 * Shows files that change very frequently (high churn).
 */
@Component
public class HotFilesProvider extends AbstractFileRuleProvider {

    private static final String RULE_CODE = "HOT_FILES";
    private static final double DEFAULT_WARNING_THRESHOLD = 10.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 20.0;

    public HotFilesProvider(DevelopmentAnalysisRepository analysisRepository,
                            CommitRepository commitRepository,
                            RuleEvaluationService ruleEvaluationService) {
        super(analysisRepository, commitRepository, ruleEvaluationService);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return DEFAULT_WARNING_THRESHOLD;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return DEFAULT_CRITICAL_THRESHOLD;
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                buildColumnDef("filePath", "File Path"),
                buildColumnDef("changeCount", "Change Count"),
                buildColumnDef("lastChangedDate", "Last Changed"),
                buildColumnDef("contributorsCount", "Contributors")
        );
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<Commit> commits, Thresholds thresholds) {
        Map<String, FileStats> fileStatsMap = new HashMap<>();

        for (Commit commit : commits) {
            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (filePath == null) continue;

                FileStats stats = fileStatsMap.computeIfAbsent(filePath, FileStats::new);
                stats.changeCount++;
                if (commit.getAuthorDate() != null &&
                        (stats.lastChangedDate == null || commit.getAuthorDate().isAfter(stats.lastChangedDate))) {
                    stats.lastChangedDate = commit.getAuthorDate();
                }
                if (commit.getAuthor() != null && commit.getAuthor().name() != null) {
                    stats.contributors.add(commit.getAuthor().name());
                }
            }
        }

        return fileStatsMap.values().stream()
                .filter(stats -> stats.changeCount >= thresholds.warning())
                .sorted((a, b) -> Integer.compare(b.changeCount, a.changeCount))
                .limit(50)
                .map(stats -> toAffectedItem(stats, thresholds))
                .toList();
    }

    private AffectedItemDto toAffectedItem(FileStats stats, Thresholds thresholds) {
        String severity = stats.changeCount >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", stats.filePath);
        metadata.put("changeCount", stats.changeCount);
        metadata.put("lastChangedDate", stats.lastChangedDate != null ? stats.lastChangedDate.toString() : null);
        metadata.put("contributorsCount", stats.contributors.size());
        metadata.put("contributors", List.copyOf(stats.contributors));

        return buildFileAffectedItem(stats.filePath, severity, metadata);
    }

    private static class FileStats {
        String filePath;
        int changeCount = 0;
        Instant lastChangedDate;
        Set<String> contributors = new HashSet<>();

        FileStats(String filePath) {
            this.filePath = filePath;
        }
    }
}
