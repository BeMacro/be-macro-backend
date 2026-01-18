package com.bemacro.integration.azure.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Azure DevOps Pull Request data transfer object.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureDevOpsPRDTO {

    private Integer pullRequestId;
    private String title;
    private String description;
    
    // Author
    private String createdByDisplayName;
    private String createdByEmail;
    private String createdById;
    
    // Branches
    private String sourceRefName;
    private String targetRefName;
    private String repositoryId;
    private String repositoryName;
    
    // State: active, abandoned, completed
    private String status;
    private boolean isDraft;
    private boolean revert;
    
    // Timestamps
    private Instant creationDate;
    private Instant closedDate;
    
    // Merge
    private String mergeStatus;
    private String mergeId;
    private String lastMergeCommitId;
    
    // Reviewers
    @Builder.Default
    private List<AzureReviewerDTO> reviewers = new ArrayList<>();
    
    // Commit references
    @Builder.Default
    private Set<String> commitShas = new HashSet<>();
    
    // Web URL
    private String webUrl;
    
    public boolean detectRevert() {
        if (title == null) return false;
        return title.toLowerCase().startsWith("revert ");
    }
}
