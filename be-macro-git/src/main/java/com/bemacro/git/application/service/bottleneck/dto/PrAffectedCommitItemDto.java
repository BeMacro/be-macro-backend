package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Data;

/**
 * Affected commit item for PR bottleneck drill-down (commitSha + orderIndex in PR).
 */
@Data
public class PrAffectedCommitItemDto {
    private String commitSha;
    private int orderIndex;
}
