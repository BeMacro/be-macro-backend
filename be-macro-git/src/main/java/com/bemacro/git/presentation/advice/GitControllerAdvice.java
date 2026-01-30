package com.bemacro.git.presentation.advice;

import com.bemacro.exception.handler.BaseControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Controller advice for git module. GitException → BaseControllerAdvice (BeMacroException) ile dönüşür.
 */
@RestControllerAdvice(basePackages = "com.bemacro.git")
@Slf4j
public class GitControllerAdvice extends BaseControllerAdvice {

    public GitControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }
}
