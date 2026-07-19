package com.bemacro.widget.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.exception.WidgetNotFoundException;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;

/**
 * Central registry that discovers and manages all Widget Providers.
 * It eliminates the need for manual Factory classes.
 */
@Slf4j
@Component
public class WidgetRegistry {

    private final Map<String, WidgetProvider<?, ?>> providers;
    private final Map<String, WidgetMetadata> metadataMap;

    /**
     * Spring automatically injects ALL beans that implement WidgetProvider.
     */
    public WidgetRegistry(List<WidgetProvider<?, ?>> widgetProviders) {
        this.providers = widgetProviders.stream()
                .collect(Collectors.toMap(
                        p -> p.getType().getFullType(),
                        Function.identity(),
                        (existing, replacement) -> {
                            log.error("Duplicate widget type detected: {}", existing.getType().getFullType());
                            Assert.requireState(false, ErrorCode.CONFLICT, "error.duplicateWidgetType", existing.getType().getFullType());
                            return existing; // Unreachable, but required by compiler
                        }
                ));

        this.metadataMap = widgetProviders.stream()
                .collect(Collectors.toMap(
                        p -> p.getType().getFullType(),
                        WidgetProvider::getMetadata
                ));

        // Log each registered widget for debugging
        if (log.isDebugEnabled()) {
            providers.keySet().forEach(type -> log.debug("Registered widget: {}", type));
        }
        log.info("Initialized WidgetRegistry with {} widgets: {}", providers.size(), providers.keySet());
    }

    /**
     * Dispatching method that finds the correct provider and executes it.
     * When the request has a subContext set, delegates to {@link WidgetProvider#getDetailData}
     * for a drill-down table view. Falls back to normal getData if detail is not supported.
     */
    @SuppressWarnings("unchecked")
    public <T extends WidgetData, R extends WidgetRequest> T getData(R request) {
        String type = request.getWidgetType();
        WidgetProvider<T, R> provider = (WidgetProvider<T, R>) providers.get(type);

        if (Objects.isNull(provider)) {
            log.warn("Widget not found: {}", type);
            throw new WidgetNotFoundException(type);
        }

        // When subContext is set, try to return detail table data
        if (StringUtils.isNotBlank(request.getSubContext())) {
            TableWidgetData detailData = provider.getDetailData(request);
            if (Objects.nonNull(detailData)) {
                log.debug("Returning detail data for widget={}, subContext={}", type, request.getSubContext());
                return (T) detailData;
            }
            log.debug("Widget {} does not support detail view, falling back to getData", type);
        }

        return provider.getData(request);
    }

    /**
     * Returns metadata for all available widgets, optionally filtered by namespace.
     */
    public List<WidgetMetadata> getAvailableWidgets(String namespace) {
        return metadataMap.values().stream()
                .filter(m -> Objects.nonNull(m.getType()))
                .filter(m -> Objects.isNull(namespace) || m.getType().startsWith(namespace + "."))
                .toList();
    }
}
