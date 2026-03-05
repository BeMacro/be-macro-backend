package com.bemacro.git.presentation.request;

import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Concrete request for GET /metrics/{widgetType}. widgetType from path; query:
 * startDate, endDate, page, size.
 * One request per widget (one HTTP call per widget).
 */
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class GetMetricsRequest extends WidgetRequest {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
    /** Set from path by controller; not bound from query. */
    private String widgetType;
    /** Context type for cross-module widgets (e.g., BOTTLENECK.*). Always "DEVELOPMENT" for git module. */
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
