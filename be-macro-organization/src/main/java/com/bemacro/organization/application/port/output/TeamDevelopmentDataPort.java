package com.bemacro.organization.application.port.output;

import com.bemacro.organization.application.dto.DevelopmentAnalysisSummary;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;

import java.util.UUID;

/**
 * Port for fetching development widget data from the git module.
 * Organization module uses this to get per-analysis widget results
 * without directly depending on the git module.
 */
public interface TeamDevelopmentDataPort {

    /**
     * Get widget data for a single analysis.
     *
     * @param analysisId The development analysis ID
     * @param widgetType Full widget type (e.g., "GIT.GIT_SUMMARY_SCORECARD")
     * @param request Widget request with date range, filters, etc.
     * @return Widget data result
     */
    WidgetData getWidgetData(UUID analysisId, String widgetType, WidgetRequest request);

    /**
     * Get detail/drill-down data for a single analysis.
     *
     * @param analysisId The development analysis ID
     * @param widgetType Full widget type
     * @param request Widget request with subContext, pagination, etc.
     * @return Detail table data
     */
    WidgetData getDetailData(UUID analysisId, String widgetType, WidgetRequest request);

    /**
     * Get analysis metadata for display enrichment.
     *
     * @param analysisId The development analysis ID
     * @return Analysis summary with name, repo, platform info
     */
    DevelopmentAnalysisSummary getAnalysisSummary(UUID analysisId);
}
