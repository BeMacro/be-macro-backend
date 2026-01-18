package com.bemacro.integration.azure.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Azure DevOps Reviewer data transfer object.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureReviewerDTO {
    
    private String id;
    private String displayName;
    private String uniqueName;  // email
    private Integer vote;       // -10=rejected, -5=waiting, 0=none, 5=with suggestions, 10=approved
    private boolean isRequired;
    private boolean hasDeclined;
}
