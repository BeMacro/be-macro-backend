package com.bemacro.git.infrastructure.adapter.bottleneck.provider;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.port.input.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Git module extension of BottleneckAffectedItemsProvider.
 * Adds direct context-based access and column definitions
 * needed by GitBottleneckWidgetDataAdapter.
 */
public interface GitBottleneckProvider extends BottleneckAffectedItemsProvider {

    List<AffectedItemDto> getAffectedItems(UUID contextId, Instant rangeStart, Instant rangeEnd);

    List<TableWidgetData.ColumnDef> getColumns();
}
