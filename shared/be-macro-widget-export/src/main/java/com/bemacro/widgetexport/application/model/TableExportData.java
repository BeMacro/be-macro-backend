package com.bemacro.widgetexport.application.model;

import java.util.List;
import java.util.Map;

public record TableExportData(
        List<ColumnInfo> columns,
        List<Map<String, Object>> rows
) {}
