package com.bemacro.dora.application.service.widget;

import com.bemacro.widget.application.dto.request.WidgetRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class DoraWidgetRequest extends WidgetRequest {

    private String environment; // null = all production environments

    @Override
    public String getWidgetType() {
        return "DORA";
    }
}
