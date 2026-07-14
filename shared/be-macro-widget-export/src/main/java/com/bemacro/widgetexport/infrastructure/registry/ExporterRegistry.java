package com.bemacro.widgetexport.infrastructure.registry;

import com.bemacro.widgetexport.application.port.output.FormatExporter;
import com.bemacro.widgetexport.application.port.output.FormatExporterLookupPort;
import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ExporterRegistry implements FormatExporterLookupPort {

    private final Map<ExportFormat, FormatExporter> exporters;

    public ExporterRegistry(List<FormatExporter> exporterList) {
        this.exporters = exporterList.stream()
                .collect(Collectors.toMap(FormatExporter::getFormat, Function.identity()));
        log.info("ExporterRegistry initialized with {} formats: {}", exporters.size(), exporters.keySet());
    }

    @Override
    public FormatExporter getExporter(ExportFormat format) {
        FormatExporter exporter = exporters.get(format);
        if (exporter == null) {
            throw new ExportException(ExportErrorCode.EXPORT_UNSUPPORTED_FORMAT,
                    "No exporter found for format: " + format);
        }
        return exporter;
    }
}
