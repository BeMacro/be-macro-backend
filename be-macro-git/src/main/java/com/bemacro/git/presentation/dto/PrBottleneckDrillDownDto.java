package com.bemacro.git.presentation.dto;

import com.bemacro.git.application.service.bottleneck.dto.PrAffectedCommitItemDto;
import lombok.Data;

import java.util.List;

/**
 * Response DTO for PR bottleneck drill-down (single PR + bottleneck type + affected commits).
 */
@Data
public class PrBottleneckDrillDownDto {
    private String prId;
    private Integer prNumber;
    private String prTitle;
    private String bottleneckType;
    private String severity;
    private List<PrAffectedCommitItemDto> affectedCommits;
    private int totalAffectedCommits;
    private int totalPrCommits;
    private double affectedPercentage;
}
