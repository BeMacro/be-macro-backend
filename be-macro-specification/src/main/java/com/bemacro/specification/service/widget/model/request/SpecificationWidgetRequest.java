package com.bemacro.specification.service.widget.model.request;

import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Request for Specification widgets.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpecificationWidgetRequest extends WidgetRequest {
    private String widgetType;

    @Override
    public String getWidgetType() {
        return widgetType;
    }
}
