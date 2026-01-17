package com.bemacro.datasource.domain.exception;

import lombok.Getter;

import java.util.List;

/**
 * Exception thrown when attempting to delete a datasource that is still in use.
 */
@Getter
public class DatasourceInUseException extends DatasourceException {

    private final List<String> dependentItemNames;

    public DatasourceInUseException(List<String> dependentItemNames) {
        super(DatasourceErrorCode.DATASOURCE_IN_USE,
                "Datasource cannot be deleted because it is in use",
                String.join(", ", dependentItemNames));
        this.dependentItemNames = dependentItemNames;
        addMetadata("dependentItems", dependentItemNames);
        addMetadata("dependentCount", dependentItemNames.size());
    }
}
