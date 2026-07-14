package com.bemacro.widgetexport.application.model;

import lombok.Builder;

@Builder
public record ColumnInfo(
        String key,
        String title,
        String type
) {}
