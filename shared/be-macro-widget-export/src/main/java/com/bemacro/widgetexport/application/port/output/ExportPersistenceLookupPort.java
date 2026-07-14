package com.bemacro.widgetexport.application.port.output;

import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;

import java.util.Collection;
import java.util.UUID;

public interface ExportPersistenceLookupPort {

    ExportPersistencePort getPort(String widgetType);

    ExportPersistencePort findPortForJob(UUID jobId);

    Collection<ExportPersistencePort> getAllPorts();
}
