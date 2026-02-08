package com.bemacro.specification.presentation.request;

import com.bemacro.widget.model.request.WidgetRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

/**
 * Request for Specification widget data. Controller sets analysisId and widgetType from path.
 */
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class SpecificationWidgetRequest extends WidgetRequest {

    private String widgetType;

    @Override
    public String getWidgetType() {
        return widgetType;
    }
}
