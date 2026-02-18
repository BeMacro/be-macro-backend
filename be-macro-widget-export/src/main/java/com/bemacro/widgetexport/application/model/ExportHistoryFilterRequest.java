package com.bemacro.widgetexport.application.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportHistoryFilterRequest {
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int size = 20;
}
