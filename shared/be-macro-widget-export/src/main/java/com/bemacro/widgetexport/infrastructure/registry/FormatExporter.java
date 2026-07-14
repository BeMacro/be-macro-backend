package com.bemacro.widgetexport.infrastructure.registry;

import com.bemacro.widgetexport.application.model.ExportMetadata;
import com.bemacro.widgetexport.domain.enums.ExportFormat;

import java.io.OutputStream;

public interface FormatExporter {

    ExportFormat getFormat();

    void export(ExportMetadata metadata, OutputStream outputStream);
}
