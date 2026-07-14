package com.bemacro.widget.application.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageCriteria {
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int size = 10;
}
