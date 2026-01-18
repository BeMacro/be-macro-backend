package com.bemacro.integration.azure.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for Azure Board response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureBoardDTO {

    private String id;
    private String name;
    private List<AzureBoardColumnDTO> columns;
}
