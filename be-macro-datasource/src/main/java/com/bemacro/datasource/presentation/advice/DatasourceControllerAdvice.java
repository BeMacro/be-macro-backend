package com.bemacro.datasource.presentation.advice;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.domain.exception.DatasourceErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceException;
import com.bemacro.datasource.domain.exception.DatasourceInUseException;
import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.response.ErrorDetails;
import com.bemacro.exception.handler.BaseControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;

/**
 * Controller advice for datasource module.
 * Extends {@link BaseControllerAdvice} for common exception handling.
 */
@RestControllerAdvice(basePackages = "com.bemacro.datasource")
@Slf4j
public class DatasourceControllerAdvice extends BaseControllerAdvice {

    public DatasourceControllerAdvice(MessageSource messageSource) {
        super(messageSource);
    }

    @ExceptionHandler(DatasourceException.class)
    public ResponseEntity<ApiResponse<Void>> handleDatasourceException(DatasourceException e, Locale locale) {
        log.error("DatasourceException occurred: {}", e.getMessage());

        Object[] args = null;
        if (e instanceof DatasourceInUseException) {
            DatasourceInUseException inUseEx = (DatasourceInUseException) e;
            String items = String.join(", ", inUseEx.getDependentItemNames());
            args = new Object[] { items };
        } else {
            args = e.getMessageParams();
        }

        DatasourceErrorCode errorCode = e.getDatasourceErrorCode();

        String localizedMessage = messageSource.getMessage(
                errorCode.getMessageKey(),
                args,
                e.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(errorCode.getCode()) // Returns String
                .status(errorCode.getHttpStatus())
                .message(localizedMessage)
                .build();

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(ApiResponse.error(errorDetails));
    }
}
