package com.bemacro.widgetexport.domain.model;

import java.util.UUID;

public record ExportFileContentInfo(
        UUID id,
        UUID exportJobId,
        byte[] fileData
) {}
