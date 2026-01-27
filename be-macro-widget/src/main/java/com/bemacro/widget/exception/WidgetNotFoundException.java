package com.bemacro.widget.exception;

public class WidgetNotFoundException extends RuntimeException {
    public WidgetNotFoundException(String widgetType) {
        super("Widget provider not found for type: " + widgetType);
    }
}
