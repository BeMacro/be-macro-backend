package com.bemacro.widgetexport.application.model;

import com.bemacro.widgetexport.application.model.TableExportData;

public record ExportMetadata(
        String widgetType,
        String widgetTitle,
        TableExportData tableData
) {}
