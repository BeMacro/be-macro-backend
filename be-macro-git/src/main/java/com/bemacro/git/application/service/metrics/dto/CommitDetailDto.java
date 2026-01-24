package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Detailed commit DTO for drill-down view.
 *
 * @author Ömer Karabaş
 */
@Builder
public record CommitDetailDto(
        // Basic info
        String sha,
        String shortSha,
        String message,
        String authorEmail,
        String authorName,
        Instant authorDate,
        String committerEmail,
        String committerName,
        Instant committerDate,
        String webUrl,
        
        // Parent info
        List<String> parentShas,
        boolean isMergeCommit,
        boolean isRevertCommit,
        
        // Linked PR
        Integer linkedPrNumber,
        String linkedPrTitle,
        
        // Metrics
        WorkTypeBreakdown workTypeBreakdown,
        double contributionScore,
        int totalAdditions,
        int totalDeletions,
        
        // File changes with work type breakdown
        List<FileChangeDetail> fileChanges
) {
    @Builder
    public record FileChangeDetail(
            String filePath,
            String changeType,
            int additions,
            int deletions,
            WorkTypeBreakdown workType,
            List<LineDetail> changedLines
    ) {}

    @Builder
    public record LineDetail(
            int lineNumber,
            String type, // NEW, MODIFIED, DELETED
            String workType, // NEW_WORK, REFACTOR, CHURN, HELP_OTHERS
            String content,
            String previousAuthor,
            Integer daysSinceLastChange
    ) {}
}
