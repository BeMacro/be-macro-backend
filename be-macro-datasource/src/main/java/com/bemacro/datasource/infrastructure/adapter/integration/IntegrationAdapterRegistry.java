package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.integration.core.adapter.IntegrationAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class IntegrationAdapterRegistry {

    private final Map<String, IntegrationAdapter> adapters;

    public IntegrationAdapterRegistry(Map<String, IntegrationAdapter> adapters) {
        this.adapters = adapters;
        adapters.keySet().forEach(id -> log.info("Registered integration adapter: {}", id));
    }

    public IntegrationAdapter getAdapter(String addonId) {
        IntegrationAdapter adapter = adapters.get(addonId);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for addon: " + addonId);
        }
        return adapter;
    }

    public Map<String, IntegrationAdapter> getAllAdapters() {
        return Map.copyOf(adapters);
    }
}
