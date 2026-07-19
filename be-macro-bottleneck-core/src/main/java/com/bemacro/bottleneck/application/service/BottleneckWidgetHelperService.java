package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ValidationException;
import com.bemacro.widget.application.dto.request.DateRange;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BottleneckWidgetHelperService {

    private final List<BottleneckWidgetDataPort> dataPorts;

    public BottleneckWidgetType parseWidgetType(String widgetType) {
        String normalized = widgetType.toUpperCase();
        if (!normalized.startsWith("BOTTLENECK_")) {
            normalized = "BOTTLENECK_" + normalized;
        }

        try {
            return BottleneckWidgetType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("widgetType",
                    "Unknown widget type: " + widgetType +
                    ". Available types: HEALTH_SCORE, SEVERITY_SUMMARY, LIST, DETAIL, AFFECTED_ITEMS",
                    widgetType);
        }
    }

    public String autoDetectContextType() {
        Assert.notEmpty(dataPorts, ErrorCode.INTERNAL_ERROR, "error.noBottleneckDataPorts");
        if (dataPorts.size() == 1) {
            return dataPorts.get(0).getContextType();
        }
        return "DEVELOPMENT";
    }

    public DateRange buildDateRange(LocalDate startDate, LocalDate endDate) {
        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now();
        return new DateRange(effectiveStart, effectiveEnd);
    }
}
