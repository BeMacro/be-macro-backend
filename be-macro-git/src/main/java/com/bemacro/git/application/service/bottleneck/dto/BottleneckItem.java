package com.bemacro.git.application.service.bottleneck.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Represents a single detected bottleneck with affected items.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BottleneckItem {
    private BottleneckType type;
    private BottleneckSeverity severity;
    private String title;
    private String description;
    private String target;
    private String comparison;
    private Integer affectedCount;
    
    // Affected items - only one will be populated based on bottleneck type
    private List<AffectedPrItem> affectedPrs;
    private List<AffectedFileItem> affectedFiles;
    private List<AffectedCommitItem> affectedCommits;
}
