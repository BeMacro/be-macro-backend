package com.bemacro.widgetexport.application.model;

public record ExportDownloadResult(
        byte[] content,
        String fileName,
        String contentType
) {}
