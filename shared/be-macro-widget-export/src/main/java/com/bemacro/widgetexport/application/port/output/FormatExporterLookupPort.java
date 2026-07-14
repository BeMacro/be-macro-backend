package com.bemacro.widgetexport.application.port.output;

import com.bemacro.widgetexport.domain.enums.ExportFormat;

public interface FormatExporterLookupPort {

    FormatExporter getExporter(ExportFormat format);
}
