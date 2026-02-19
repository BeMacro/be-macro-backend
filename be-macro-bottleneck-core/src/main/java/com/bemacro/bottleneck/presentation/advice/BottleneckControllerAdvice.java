package com.bemacro.bottleneck.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Controller advice for bottleneck module.
 * Handles exceptions thrown by bottleneck controllers.
 */
@RestControllerAdvice(basePackages = "com.bemacro.bottleneck")
@Slf4j
public class BottleneckControllerAdvice extends BaseControllerAdvice {

    public BottleneckControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}
