package com.bemacro.integration.azure.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO for Azure Board Column.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureBoardColumnDTO {

    private String id;
    private String name;
    private String columnType;
    private Boolean isSplit;
    private Integer itemLimit;
    private Map<String, String> stateMappings;
}
