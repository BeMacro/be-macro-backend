package com.bemacro.integration.gitlab.domain;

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
 * Merge Request data transfer object.
 * Contains all MR metadata fetched from GitLab API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergeRequestDTO {

    private Long id;
    private Integer iid;
    private String title;
    private String description;
    
    // Author
    private String authorUsername;
    private String authorEmail;
    
    // Branches
    private String sourceBranch;
    private String targetBranch;
    private String sourceProjectId;
    private String targetProjectId;
    
    // State
    private MRState state;
    private boolean draft;
    private boolean workInProgress;
    private boolean revert;
    private String revertedMRIid;
    
    // Timestamps
    private Instant createdAt;
    private Instant updatedAt;
    private Instant mergedAt;
    private Instant closedAt;
    
    // Stats - from with_stats=true
    private Integer additions;
    private Integer deletions;
    private Integer changesCount;
    
    // Merge info
    private String mergedBy;
    private String mergeCommitSha;
    
    // Approvals
    private boolean approved;
    private Integer approvalsRequired;
    private Integer approvalsLeft;
    @Builder.Default
    private List<String> approvedBy = new ArrayList<>();
    
    // Commit references
    @Builder.Default
    private Set<String> commitShas = new HashSet<>();
    
    // Web URL
    private String webUrl;
    
    // Raw JSON
    private String rawJson;
    
    /**
     * Detect if this MR is a revert based on title.
     */
    public boolean detectRevert() {
        if (title == null) return false;
        String lowerTitle = title.toLowerCase();
        return lowerTitle.startsWith("revert ") 
            || lowerTitle.matches("^revert\\s*[\"'].*");
    }
}
