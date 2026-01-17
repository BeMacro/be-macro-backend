package com.bemacro.exception.handler;

import com.bemacro.exception.BeMacroException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ErrorCodeProvider;
import com.bemacro.exception.response.ErrorDetails;
import com.bemacro.exception.response.ValidationError;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Locale;

/**
 * Base controller advice providing common exception handling logic.
 * Extend this class in your module and annotate with {@code @RestControllerAdvice}.
 *
 * <p>Example usage in a module:</p>
 * <pre>
 * {@code @RestControllerAdvice(basePackages = "com.bemacro.datasource")}
 * public class DatasourceControllerAdvice extends BaseControllerAdvice {
 *     public DatasourceControllerAdvice(MessageSource messageSource) {
 *         super(messageSource);
 *     }
 * }
 * </pre>
 */
@Slf4j
@RequiredArgsConstructor
public abstract class BaseControllerAdvice {

    protected final MessageSource messageSource;

    /**
     * Handles all BeMacroException and its subclasses.
     */
    @ExceptionHandler(BeMacroException.class)
    public ResponseEntity<ErrorDetails> handleBeMacroException(
            BeMacroException ex,
            Locale locale,
            HttpServletRequest request) {

        ErrorCodeProvider errorCode = ex.getErrorCode();

        log.error("[{}] {} - {}", errorCode.getCode(), errorCode.getHttpStatus(), ex.getMessage(), ex);

        String localizedMessage = resolveMessage(
                errorCode.getMessageKey(),
                ex.getMessageParams(),
                ex.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(errorCode.getCode())
                .status(errorCode.getHttpStatus())
                .message(ex.getMessage())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .details(ex.getMetadata().isEmpty() ? null : ex.getMetadata())
                .build();

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles validation errors from @Valid annotations.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleValidationException(
            MethodArgumentNotValidException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Validation error: {}", ex.getMessage());

        List<ValidationError> validationErrors = ex.getBindingResult()
                .getAllErrors()
                .stream()
                .map(error -> {
                    String field = error instanceof FieldError fe ? fe.getField() : error.getObjectName();
                    Object rejectedValue = error instanceof FieldError fe ? fe.getRejectedValue() : null;
                    String localizedFieldMessage = messageSource.getMessage(error, locale);

                    return ValidationError.builder()
                            .field(field)
                            .message(error.getDefaultMessage())
                            .localizedMessage(localizedFieldMessage)
                            .rejectedValue(rejectedValue)
                            .build();
                })
                .toList();

        String localizedMessage = resolveMessage(
                ErrorCode.VALIDATION_ERROR.getMessageKey(),
                null,
                "Validation failed",
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.VALIDATION_ERROR.getCode())
                .status(ErrorCode.VALIDATION_ERROR.getHttpStatus())
                .message("Validation failed")
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .validationErrors(validationErrors)
                .build();

        return ResponseEntity
                .status(ErrorCode.VALIDATION_ERROR.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles missing request parameters.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorDetails> handleMissingParameter(
            MissingServletRequestParameterException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Missing parameter: {}", ex.getParameterName());

        String localizedMessage = resolveMessage(
                ErrorCode.BAD_REQUEST.getMessageKey(),
                new Object[]{ex.getParameterName()},
                ex.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.BAD_REQUEST.getCode())
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .message(ex.getMessage())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles type mismatch in request parameters.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDetails> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Type mismatch for parameter '{}': {}", ex.getName(), ex.getValue());

        String localizedMessage = resolveMessage(
                ErrorCode.BAD_REQUEST.getMessageKey(),
                new Object[]{ex.getName(), ex.getValue()},
                ex.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.BAD_REQUEST.getCode())
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .message("Invalid parameter type: " + ex.getName())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles malformed JSON or unreadable request body.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDetails> handleMessageNotReadable(
            HttpMessageNotReadableException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Message not readable: {}", ex.getMessage());

        String localizedMessage = resolveMessage(
                ErrorCode.BAD_REQUEST.getMessageKey(),
                null,
                "Request body is not readable",
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.BAD_REQUEST.getCode())
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .message("Request body is not readable")
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles HTTP method not allowed.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDetails> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Method not allowed: {} for {}", ex.getMethod(), request.getRequestURI());

        String localizedMessage = resolveMessage(
                ErrorCode.METHOD_NOT_ALLOWED.getMessageKey(),
                new Object[]{ex.getMethod()},
                ex.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.METHOD_NOT_ALLOWED.getCode())
                .status(ErrorCode.METHOD_NOT_ALLOWED.getHttpStatus())
                .message(ex.getMessage())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.METHOD_NOT_ALLOWED.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles unsupported media type.
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorDetails> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Unsupported media type: {}", ex.getContentType());

        String localizedMessage = resolveMessage(
                ErrorCode.UNSUPPORTED_MEDIA_TYPE.getMessageKey(),
                new Object[]{ex.getContentType()},
                ex.getMessage(),
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.UNSUPPORTED_MEDIA_TYPE.getCode())
                .status(ErrorCode.UNSUPPORTED_MEDIA_TYPE.getHttpStatus())
                .message(ex.getMessage())
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.UNSUPPORTED_MEDIA_TYPE.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Handles resource not found (404 for static resources).
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDetails> handleNoResourceFound(
            NoResourceFoundException ex,
            Locale locale,
            HttpServletRequest request) {

        log.warn("Resource not found: {}", request.getRequestURI());

        String localizedMessage = resolveMessage(
                ErrorCode.NOT_FOUND.getMessageKey(),
                null,
                "Resource not found",
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.NOT_FOUND.getCode())
                .status(ErrorCode.NOT_FOUND.getHttpStatus())
                .message("Resource not found")
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.NOT_FOUND.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Fallback handler for all uncaught exceptions.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGenericException(
            Exception ex,
            Locale locale,
            HttpServletRequest request) {

        log.error("Unexpected error occurred", ex);

        String localizedMessage = resolveMessage(
                ErrorCode.INTERNAL_ERROR.getMessageKey(),
                null,
                "An unexpected error occurred",
                locale);

        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(ErrorCode.INTERNAL_ERROR.getCode())
                .status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .message("An unexpected error occurred")
                .localizedMessage(localizedMessage)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity
                .status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .body(errorDetails);
    }

    /**
     * Resolves a localized message from the message source.
     */
    protected String resolveMessage(String messageKey, Object[] args, String defaultMessage, Locale locale) {
        return messageSource.getMessage(messageKey, args, defaultMessage, locale);
    }

    /**
     * Build an ErrorDetails object. Subclasses can override to customize.
     */
    protected ErrorDetails buildErrorDetails(
            ErrorCodeProvider errorCode,
            String message,
            String localizedMessage,
            String path) {
        return ErrorDetails.builder()
                .code(errorCode.getCode())
                .status(errorCode.getHttpStatus())
                .message(message)
                .localizedMessage(localizedMessage)
                .path(path)
                .build();
    }
}
