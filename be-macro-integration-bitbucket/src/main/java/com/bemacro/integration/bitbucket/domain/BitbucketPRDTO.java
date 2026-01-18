package com.bemacro.integration.bitbucket.domain;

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
 * Bitbucket Pull Request data transfer object.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BitbucketPRDTO {

    private Long id;
    private String title;
    private String description;
    
    // Author
    private String authorUsername;
    private String authorDisplayName;
    private String authorAccountId;
    
    // Branches
    private String sourceBranch;
    private String targetBranch;
    private String sourceRepoFullName;
    private String targetRepoFullName;
    
    // State: OPEN, MERGED, DECLINED, SUPERSEDED
    private String state;
    private boolean revert;
    
    // Timestamps
    private Instant createdOn;
    private Instant updatedOn;
    
    // Participants
    @Builder.Default
    private List<String> reviewers = new ArrayList<>();
    @Builder.Default
    private List<String> approvedBy = new ArrayList<>();
    
    // Commit references
    @Builder.Default
    private Set<String> commitShas = new HashSet<>();
    
    // Stats
    private Integer commentCount;
    private Integer taskCount;
    
    // Web URL
    private String webUrl;
    
    public boolean detectRevert() {
        if (title == null) return false;
        return title.toLowerCase().startsWith("revert ");
    }
}
