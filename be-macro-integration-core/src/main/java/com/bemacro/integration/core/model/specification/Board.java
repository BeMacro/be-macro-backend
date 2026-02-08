package com.bemacro.integration.core.model.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Board {
    private String id;
    private String name;
    private String type;
    private String projectKey;
    private String projectId;
}
