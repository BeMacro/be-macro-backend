package com.bemacro.bottleneck.application.dto.widget;

import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Request for bottleneck widgets.
 * Has its own contextType to determine which module's data to use.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class BottleneckWidgetRequest extends WidgetRequest {

    private BottleneckWidgetType bottleneckWidgetType;

    private String contextType;

    @Override
    public String getWidgetType() {
        return bottleneckWidgetType != null ? bottleneckWidgetType.getFullType() : null;
    }
}
