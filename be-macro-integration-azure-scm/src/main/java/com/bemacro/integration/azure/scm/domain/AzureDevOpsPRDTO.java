package com.bemacro.integration.azure.scm.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureDevOpsPRDTO {

    private Integer pullRequestId;
    private String title;
    private String description;
    private String createdByDisplayName;
    private String createdByEmail;
    private String createdById;
    private String sourceRefName;
    private String targetRefName;
    private String repositoryId;
    private String repositoryName;
    private String status;
    private boolean isDraft;
    private boolean revert;
    private Instant creationDate;
    private Instant closedDate;
    private String mergeStatus;
    private String mergeId;
    private String lastMergeCommitId;
    @Builder.Default
    private List<AzureReviewerDTO> reviewers = new ArrayList<>();
    @Builder.Default
    private Set<String> commitShas = new HashSet<>();
    private String webUrl;

    public boolean detectRevert() {
        if (title == null) return false;
        return title.toLowerCase().startsWith("revert ");
    }
}
