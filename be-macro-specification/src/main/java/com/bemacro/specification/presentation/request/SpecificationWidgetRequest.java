package com.bemacro.specification.presentation.request;

import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Request for Specification widget data. Controller sets analysisId and widgetType from path.
 */
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class SpecificationWidgetRequest extends WidgetRequest {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    private String widgetType;

    /**
     * Context type for cross-module widgets (e.g., BOTTLENECK.*).
     * Always "SPECIFICATION" for specification module.
     */
    private String contextType;

    @Override
    public DateRange getDateRange() {
        if (startDate == null || endDate == null) {
            return null;
        }
        return DateRange.builder().startDate(startDate).endDate(endDate).build();
    }

    @Override
    public String getWidgetType() {
        return widgetType;
    }
}
