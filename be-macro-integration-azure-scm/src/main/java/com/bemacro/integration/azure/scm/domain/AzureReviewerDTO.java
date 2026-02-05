package com.bemacro.integration.azure.scm.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureReviewerDTO {

    private String id;
    private String displayName;
    private String uniqueName;
    private Integer vote;
    private boolean isRequired;
    private boolean hasDeclined;
}
