package com.bemacro.platform.datasource.registry;

import com.bemacro.exception.model.ErrorCode;
import com.bemacro.exception.base.BusinessException;
import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class IntegrationAdapterRegistry {

    private final Map<String, DatasourceIntegrationAdapter> adapters;

    // Spring auto-wires the list of all beans implementing
    // DatasourceIntegrationAdapter
    public IntegrationAdapterRegistry(List<DatasourceIntegrationAdapter> adapterList) {
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(DatasourceIntegrationAdapter::getAddonId, Function.identity()));

        log.info("Registered {} integration adapters: {}", adapters.size(), adapters.keySet());
    }

    public DatasourceIntegrationAdapter getAdapter(String addonId) {
        return Optional.ofNullable(adapters.get(addonId))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.NOT_FOUND,
                        "Integration adapter not found for addon: " + addonId));
    }

    public List<String> getSupportedAddons() {
        return adapters.keySet().stream().toList();
    }
}
