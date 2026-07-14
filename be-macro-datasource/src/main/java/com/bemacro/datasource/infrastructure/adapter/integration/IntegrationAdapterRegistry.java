package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.datasource.application.port.output.IntegrationAdapterLookupPort;
import com.bemacro.datasource.application.port.output.IntegrationPort;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class IntegrationAdapterRegistry implements IntegrationAdapterLookupPort {

    private final Map<String, IntegrationPort> adapters;

    public IntegrationAdapterRegistry(Map<String, IntegrationPort> adapters) {
        this.adapters = adapters;
        adapters.keySet().forEach(id -> log.info("Registered integration adapter: {}", id));
    }

    @Override
    public IntegrationPort getAdapter(String addonId) {
        IntegrationPort adapter = adapters.get(addonId);
        Assert.requireNotNull(adapter, ErrorCode.NOT_FOUND, "error.adapterNotFound", addonId);
        return adapter;
    }

    public Map<String, IntegrationPort> getAllAdapters() {
        return Map.copyOf(adapters);
    }
}