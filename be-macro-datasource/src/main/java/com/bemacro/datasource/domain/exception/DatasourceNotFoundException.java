package com.bemacro.datasource.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a datasource is not found.
 */
public class DatasourceNotFoundException extends DatasourceException {

    public DatasourceNotFoundException(UUID id) {
        super(DatasourceErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found with id: " + id, id);
        addMetadata("datasourceId", id);
    }

    public DatasourceNotFoundException(String name) {
        super(DatasourceErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found with name: " + name, name);
        addMetadata("datasourceName", name);
    }
}
