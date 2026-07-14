package com.bemacro.widgetexport.infrastructure.adapter;

import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widgetexport.application.port.output.WidgetDataTableAdapter;
import com.bemacro.widgetexport.application.port.output.WidgetDataTableAdapterLookupPort;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class WidgetDataTableAdapterRegistry implements WidgetDataTableAdapterLookupPort {

    private final List<WidgetDataTableAdapter> adapters;

    public WidgetDataTableAdapterRegistry(List<WidgetDataTableAdapter> adapterList) {
        this.adapters = adapterList;
        log.info("WidgetDataTableAdapterRegistry initialized with {} adapters", adapters.size());
    }

    @Override
    public WidgetDataTableAdapter getAdapter(WidgetData data) {
        return adapters.stream()
                .filter(a -> a.supports(data))
                .findFirst()
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_UNSUPPORTED_WIDGET_TYPE,
                        "No table adapter for: " + data.getClass().getSimpleName()));
    }
}
