package com.bemacro.widgetexport.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.bemacro.widgetexport")
public class WidgetExportControllerAdvice extends BaseControllerAdvice {

    public WidgetExportControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}
