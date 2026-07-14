package com.bemacro.organization.application.dto;

import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Concrete WidgetRequest used internally by team metrics service
 * to invoke widget providers through the port adapters.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TeamWidgetRequest extends WidgetRequest {

    private String type;

    @Override
    public String getWidgetType() {
        return type;
    }
}
