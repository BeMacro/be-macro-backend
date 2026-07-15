package com.bemacro.organization.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.bemacro.organization")
public class OrganizationControllerAdvice extends BaseControllerAdvice {

    public OrganizationControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}