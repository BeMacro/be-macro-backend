package com.bemacro.integration.core.presentation.model.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Sprint {
    private String id;
    private String name;
    private String state;
    private Instant startDate;
    private Instant endDate;
    private String boardId;
}
