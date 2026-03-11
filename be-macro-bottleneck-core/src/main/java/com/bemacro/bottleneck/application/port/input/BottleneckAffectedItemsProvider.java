package com.bemacro.bottleneck.application.port.input;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;

import java.time.Instant;
import java.util.List;

/**
 * Interface for providing affected items for a specific bottleneck rule.
 */
public interface BottleneckAffectedItemsProvider {
    List<AffectedItemDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd);
    String getRuleCode();

    default List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Name")
                        .dataIndex("displayName")
                        .key("displayName")
                        .sorter(true)
                        .build()
        );
    }
}
