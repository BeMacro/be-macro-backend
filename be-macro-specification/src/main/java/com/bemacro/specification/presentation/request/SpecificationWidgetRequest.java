package com.bemacro.specification.presentation.request;

import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.Objects;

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
        if (Objects.isNull(startDate) || Objects.isNull(endDate)) {
            return null;
        }
        return new DateRange(startDate, endDate);
    }

    @Override
    public String getWidgetType() {
        return widgetType;
    }
}
