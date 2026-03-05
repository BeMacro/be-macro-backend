package com.bemacro.git.infrastructure.adapter.bottleneck.provider;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.widget.application.dto.response.TableWidgetData;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Provider interface for bottleneck-specific affected items.
 * Each bottleneck type implements this to provide its own:
 * - Column definitions
 * - Affected items data with specific metadata
 */
public interface BottleneckAffectedItemsProvider {

    /**
     * Returns the rule code this provider handles (e.g., "LARGE_COMMITS", "HOT_FILES").
     */
    String getRuleCode();

    /**
     * Returns affected items for this bottleneck type.
     *
     * @param analysisId Development analysis ID
     * @param rangeStart Start of date range
     * @param rangeEnd End of date range
     * @return List of affected items with bottleneck-specific metadata
     */
    List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd);

    /**
     * Returns column definitions for the affected items table.
     * Each provider defines its own columns based on what data it provides.
     */
    List<TableWidgetData.ColumnDef> getColumns();
}
