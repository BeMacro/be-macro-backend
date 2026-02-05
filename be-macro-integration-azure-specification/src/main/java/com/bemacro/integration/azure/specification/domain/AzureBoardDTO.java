package com.bemacro.integration.azure.specification.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureBoardDTO {

    private String id;
    private String name;
    private List<AzureBoardColumnDTO> columns;
}
