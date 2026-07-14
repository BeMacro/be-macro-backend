package com.bemacro.dora.application.service.widget;

import com.bemacro.widget.domain.WidgetType;
import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public enum DoraWidgetType implements WidgetType {
    DEPLOYMENT_FREQUENCY_SCORECARD("DEPLOYMENT_FREQUENCY_SCORECARD", "Deployment Frequency", "Current deployment frequency with trend"),
    LEAD_TIME_SCORECARD("LEAD_TIME_SCORECARD", "Lead Time for Changes", "Median lead time with trend"),
    CHANGE_FAILURE_RATE_SCORECARD("CHANGE_FAILURE_RATE_SCORECARD", "Change Failure Rate", "Change failure rate percentage"),
    RECOVERY_TIME_SCORECARD("RECOVERY_TIME_SCORECARD", "Recovery Time", "Median recovery time after failures"),
    DORA_OVERVIEW_SCORECARD("OVERVIEW_SCORECARD", "DORA Overview", "All four DORA metrics summary"),
    DEPLOYMENT_FREQUENCY_TREND("DEPLOYMENT_FREQUENCY_TREND", "DF Trend", "Deployment frequency over time"),
    LEAD_TIME_TREND("LEAD_TIME_TREND", "Lead Time Trend", "Lead time trend over time"),
    CHANGE_FAILURE_RATE_TREND("CHANGE_FAILURE_RATE_TREND", "CFR Trend", "Change failure rate trend over time"),
    RECOVERY_TIME_TREND("RECOVERY_TIME_TREND", "Recovery Time Trend", "Recovery time trend over time"),
    DORA_COMBINED_TREND("COMBINED_TREND", "DORA Combined Trend", "All four metrics trend combined"),
    DEPLOYMENT_LIST("DEPLOYMENT_LIST", "Deployment List", "All deployments table"),
    FAILED_DEPLOYMENT_LIST("FAILED_DEPLOYMENT_LIST", "Failed Deployments", "Failed deployments only"),
    LEAD_TIME_BREAKDOWN("LEAD_TIME_BREAKDOWN", "Lead Time Breakdown", "Coding/Review/Merge/Deploy breakdown"),
    DF_BY_ENVIRONMENT("DF_BY_ENVIRONMENT", "DF by Environment", "Deployment frequency per environment");

    private final String name;
    private final String title;
    private final String description;

    @Override
    public String getNamespace() {
        return "DORA";
    }

    @Override
    public String getFullType() {
        return "DORA." + name;
    }
}
