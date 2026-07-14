package com.bemacro.datasource.application.port.output;

/**
 * Port for resolving the integration adapter registered for a given addon id.
 * Infrastructure registry {@code IntegrationAdapterRegistry} implements this.
 */
public interface IntegrationAdapterLookupPort {

    IntegrationPort getAdapter(String addonId);

}