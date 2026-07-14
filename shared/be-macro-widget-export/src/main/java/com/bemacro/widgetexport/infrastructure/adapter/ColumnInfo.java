package com.bemacro.widgetexport.infrastructure.adapter;

import lombok.Builder;

@Builder
public record ColumnInfo(
        String key,
        String title,
        String type
) {}
