package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class IntegrationAdapterRegistry {

    private final Map<String, DatasourceIntegrationAdapter> adapters = new ConcurrentHashMap<>();

    public IntegrationAdapterRegistry(List<DatasourceIntegrationAdapter> adapterList) {
        adapterList.forEach(adapter -> {
            String addonId = adapter.getAddonId();
            adapters.put(addonId, adapter);
            log.info("Registered integration adapter: {}", addonId);
        });
    }

    public DatasourceIntegrationAdapter getAdapter(String addonId) {
        DatasourceIntegrationAdapter adapter = adapters.get(addonId);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for addon: " + addonId);
        }
        return adapter;
    }

    public Map<String, DatasourceIntegrationAdapter> getAllAdapters() {
        return Map.copyOf(adapters);
    }
}
