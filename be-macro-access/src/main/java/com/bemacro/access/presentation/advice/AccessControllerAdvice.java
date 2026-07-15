package com.bemacro.access.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.bemacro.access")
public class AccessControllerAdvice extends BaseControllerAdvice {

    public AccessControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}