package com.bemacro.widgetexport.application.port.output;

public interface ExportConfigurationPort {

    int getMaxExportsPerUser();

    long getAsyncThreshold();

    long getMaxRows();

    int getFailedExportRetentionDays();
}
