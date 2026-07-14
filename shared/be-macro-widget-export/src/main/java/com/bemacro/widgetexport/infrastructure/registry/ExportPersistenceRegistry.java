package com.bemacro.widgetexport.infrastructure.registry;

import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.application.port.output.ExportPersistenceLookupPort;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ExportPersistenceRegistry implements ExportPersistenceLookupPort {

    private final Map<String, ExportPersistencePort> ports;

    public ExportPersistenceRegistry(List<ExportPersistencePort> portList) {
        this.ports = portList.stream()
                .collect(Collectors.toMap(ExportPersistencePort::getNamespace, Function.identity()));
        log.info("ExportPersistenceRegistry initialized with {} ports: {}", ports.size(), ports.keySet());
    }

    @Override
    public ExportPersistencePort getPort(String widgetType) {
        String namespace = extractNamespace(widgetType);
        ExportPersistencePort port = ports.get(namespace);
        if (port == null) {
            throw new ExportException(ExportErrorCode.EXPORT_NAMESPACE_NOT_FOUND,
                    "No export persistence port found for namespace: " + namespace);
        }
        return port;
    }

    @Override
    public ExportPersistencePort findPortForJob(UUID jobId) {
        return ports.values().stream()
                .filter(p -> p.findJob(jobId).isPresent())
                .findFirst()
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "Export job not found: " + jobId));
    }

    @Override
    public Collection<ExportPersistencePort> getAllPorts() {
        return ports.values();
    }

    private String extractNamespace(String widgetType) {
        int dotIndex = widgetType.indexOf('.');
        if (dotIndex <= 0) {
            throw new ExportException(ExportErrorCode.EXPORT_UNSUPPORTED_WIDGET_TYPE,
                    "Invalid widget type format: " + widgetType + ". Expected format: NAMESPACE.WIDGET_NAME");
        }
        return widgetType.substring(0, dotIndex);
    }
}
