package com.bemacro.widgetexport.application.model;

import com.bemacro.widgetexport.infrastructure.adapter.TableExportData;

public record ExportMetadata(
        String widgetType,
        String widgetTitle,
        TableExportData tableData
) {}
