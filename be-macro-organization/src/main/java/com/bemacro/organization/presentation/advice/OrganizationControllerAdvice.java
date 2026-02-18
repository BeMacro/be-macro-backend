package com.bemacro.organization.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.bemacro.organization")
@Slf4j
public class OrganizationControllerAdvice extends BaseControllerAdvice {

    public OrganizationControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}
