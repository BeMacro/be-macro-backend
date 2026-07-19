package com.bemacro.dora.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.application.port.output.DoraEnvironmentConfigRepository;
import com.bemacro.dora.application.service.widget.AbstractDoraWidgetProvider;
import com.bemacro.dora.application.service.widget.DoraWidgetRequest;
import com.bemacro.dora.application.service.widget.DoraWidgetType;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class FailedDeploymentTable extends AbstractDoraWidgetProvider<TableWidgetData> {

    public FailedDeploymentTable(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.FAILED_DEPLOYMENT_LIST;
    }

    @Override
    public TableWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        DateRange dateRange = getEffectiveDateRange(request, 30);
        Instant start = toStartOfDayUtc(dateRange.getStartDate());
        Instant end = toEndOfDayUtc(dateRange.getEndDate());

        List<Deployment> deployments = getProductionDeployments(request, start, end);

        // Filter to only failed deployments
        List<Deployment> failedDeployments = deployments.stream()
                .filter(d -> d.getStatus() != null && d.getStatus().isFailed())
                .sorted(Comparator.comparing(
                        Deployment::getCompletedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long total = failedDeployments.size();

        // Apply pagination
        PageCriteria pageCriteria = request.getPage();
        int page = pageCriteria.getPage();
        int size = pageCriteria.getSize() > 0 ? pageCriteria.getSize() : 20;
        int from = page * size;
        int to = Math.min(from + size, failedDeployments.size());

        List<Deployment> pageContent;
        if (from >= failedDeployments.size()) {
            pageContent = List.of();
        } else {
            pageContent = failedDeployments.subList(from, to);
        }

        List<Map<String, Object>> rows = pageContent.stream()
                .map(this::mapToRow)
                .toList();

        return TableWidgetData.builder()
                .rows(rows)
                .total(total)
                .columns(getColumns())
                .build();
    }

    private Map<String, Object> mapToRow(Deployment deployment) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", deployment.getId() != null ? deployment.getId().toString() : "");
        row.put("environment", deployment.getEnvironment() != null ? deployment.getEnvironment() : "");
        row.put("status", deployment.getStatus() != null ? deployment.getStatus().getDisplayName() : "");
        row.put("commitSha", deployment.getCommitSha() != null ? deployment.getCommitSha() : "");
        row.put("pipelineName", deployment.getPipelineName() != null ? deployment.getPipelineName() : "");
        row.put("startedAt", deployment.getStartedAt() != null ? deployment.getStartedAt().toString() : "");
        row.put("completedAt", deployment.getCompletedAt() != null ? deployment.getCompletedAt().toString() : "");
        row.put("triggeredBy", deployment.getTriggeredBy() != null ? deployment.getTriggeredBy() : "");
        return row;
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                column("Environment", "environment", true),
                column("Status", "status", true),
                column("Commit SHA", "commitSha", false),
                column("Pipeline", "pipelineName", true),
                column("Started At", "startedAt", true),
                column("Completed At", "completedAt", true),
                column("Triggered By", "triggeredBy", true)
        );
    }

    private TableWidgetData.ColumnDef column(String title, String key, boolean sortable) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(key)
                .key(key)
                .sorter(sortable)
                .build();
    }
}
