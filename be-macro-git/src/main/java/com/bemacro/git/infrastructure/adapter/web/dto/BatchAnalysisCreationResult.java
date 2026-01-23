package com.bemacro.git.infrastructure.adapter.web.dto;

import lombok.Builder;

import java.util.List;
import java.util.UUID;

/**
 * Response DTO for batch analysis creation.
 * 
 * Returned when analysisMode = SEPARATE and multiple analyses are created.
 * For COMBINED mode or single repo, a standard DevelopmentAnalysisDto is returned instead.
 *
 * @author Omer Karabas
 */
@Builder
public record BatchAnalysisCreationResult(
        /**
         * Total number of analyses created.
         */
        int totalCreated,
        
        /**
         * List of created analysis summaries.
         */
        List<CreatedAnalysisSummary> analyses,
        
        /**
         * The separation strategy used.
         */
        String separateBy,
        
        /**
         * Informational message.
         */
        String message
) {
    
    /**
     * Summary of a single created analysis.
     */
    @Builder
    public record CreatedAnalysisSummary(
            UUID id,
            String name,
            String organization,
            String repositoryFullName,
            String status
    ) {}
    
    /**
     * Creates a result for single analysis creation (COMBINED mode or single repo).
     */
    public static BatchAnalysisCreationResult single(UUID id, String name) {
        return BatchAnalysisCreationResult.builder()
                .totalCreated(1)
                .analyses(List.of(CreatedAnalysisSummary.builder()
                        .id(id)
                        .name(name)
                        .status("PENDING")
                        .build()))
                .message("Analysis created successfully")
                .build();
    }
    
    /**
     * Creates a result for batch analysis creation (SEPARATE mode).
     */
    public static BatchAnalysisCreationResult batch(List<CreatedAnalysisSummary> analyses, String separateBy) {
        return BatchAnalysisCreationResult.builder()
                .totalCreated(analyses.size())
                .analyses(analyses)
                .separateBy(separateBy)
                .message(String.format("Created %d analyses (separated by %s)", analyses.size(), separateBy.toLowerCase()))
                .build();
    }
}
