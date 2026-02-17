package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.application.port.output.IntegrationPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class IntegrationAdapterRegistry {

    private final Map<String, IntegrationPort> adapters;

    public IntegrationAdapterRegistry(Map<String, IntegrationPort> adapters) {
        this.adapters = adapters;
        adapters.keySet().forEach(id -> log.info("Registered integration adapter: {}", id));
    }

    public IntegrationPort getAdapter(String addonId) {
        IntegrationPort adapter = adapters.get(addonId);
        Assert.requireNotNull(adapter, ErrorCode.NOT_FOUND, "error.adapterNotFound", addonId);
        return adapter;
    }

    public Map<String, IntegrationPort> getAllAdapters() {
        return Map.copyOf(adapters);
    }
}
