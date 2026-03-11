package com.bemacro.widget.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableWidgetData implements WidgetData {

    // The actual rows (Renamed from dataSource to avoid confusion)
    private List<Map<String, Object>> rows;

    // Server-side pagination total
    private long total;

    // Optional: Dynamic column definitions if the backend controls the view
    private List<ColumnDef> columns;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ColumnDef {
        private String title;
        private String dataIndex;
        private String key;
        private boolean sorter;

        // Filter capabilities (for AntD Table filters)
        private List<FilterOption> filterOptions;
        private boolean filterMultiple;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FilterOption {
        private String text;  // Display label (e.g., "Merged")
        private String value; // Filter value (e.g., "MERGED")
    }
}
