package com.bemacro.widget.model.request;

import com.bemacro.widget.domain.SortDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SortCriteria {
    private String field;
    private SortDirection direction;
}
