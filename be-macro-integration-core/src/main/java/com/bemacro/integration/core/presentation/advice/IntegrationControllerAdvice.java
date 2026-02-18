package com.bemacro.integration.core.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.bemacro.integration")
@Slf4j
public class IntegrationControllerAdvice extends BaseControllerAdvice {

    public IntegrationControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}
