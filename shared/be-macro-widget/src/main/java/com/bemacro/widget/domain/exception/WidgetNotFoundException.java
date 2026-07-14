package com.bemacro.widget.domain.exception;

import com.bemacro.exception.ResourceNotFoundException;

public class WidgetNotFoundException extends ResourceNotFoundException {

    public WidgetNotFoundException(String widgetType) {
        super("Widget provider not found for type: " + widgetType);
        addMetadata("widgetType", widgetType);
    }
}
