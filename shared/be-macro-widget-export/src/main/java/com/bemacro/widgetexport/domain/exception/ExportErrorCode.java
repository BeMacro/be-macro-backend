package com.bemacro.widgetexport.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ExportErrorCode implements ErrorCodeProvider {

    EXPORT_NOT_FOUND("export.error.notFound", 404),
    EXPORT_ALREADY_PROCESSING("export.error.alreadyProcessing", 409),
    EXPORT_FAILED("export.error.failed", 500),
    EXPORT_UNSUPPORTED_FORMAT("export.error.unsupportedFormat", 400),
    EXPORT_UNSUPPORTED_WIDGET_TYPE("export.error.unsupportedWidgetType", 400),
    EXPORT_NO_DATA("export.error.noData", 404),
    EXPORT_MAX_ROWS_EXCEEDED("export.error.maxRowsExceeded", 400),
    EXPORT_NAMESPACE_NOT_FOUND("export.error.namespaceNotFound", 400),
    EXPORT_PIN_LIMIT_REACHED("export.error.pinLimitReached", 400),
    EXPORT_FILE_GENERATION_FAILED("export.error.fileGenerationFailed", 500);

    private final String messageKey;
    private final int httpStatus;
}
