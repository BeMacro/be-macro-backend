package com.bemacro.common.handler;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.response.ErrorDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;

@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    @ExceptionHandler(BeMacroException.class)
    public ResponseEntity<ApiResponse<Void>> handleBeMacroException(
            BeMacroException ex,
            HttpServletRequest request) {
        Locale locale = LocaleContextHolder.getLocale();
        String localizedMessage = getLocalizedMessage(ex.getErrorCode().getMessageKey(), ex.getMessageParams(), locale);

        ErrorDetails error = ErrorDetails.builder()
                .code(ex.getErrorCode().getCode())
                .status(ex.getErrorCode().getHttpStatus())
                .message(ex.getMessage())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .details(ex.getMetadata())
                .build();

        return ResponseEntity
                .status(ex.getErrorCode().getHttpStatus())
                .body(ApiResponse.error(error));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error", ex);

        ErrorDetails error = ErrorDetails.builder()
                .code(ErrorCode.INTERNAL_ERROR.getCode())
                .status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .message("An unexpected error occurred")
                .localizedMessage("Beklenmeyen bir hata olustu")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(500).body(ApiResponse.error(error));
    }

    private String getLocalizedMessage(String key, Object[] params, Locale locale) {
        try {
            return messageSource.getMessage(key, params, locale);
        } catch (Exception e) {
            return key;
        }
    }
}
