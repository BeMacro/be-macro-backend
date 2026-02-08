package com.bemacro.integration.azure.specification.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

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
