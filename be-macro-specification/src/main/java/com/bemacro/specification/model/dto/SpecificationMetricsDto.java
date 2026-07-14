package com.bemacro.specification.model.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class SpecificationMetricsDto {
    private int totalItems;
    private int backlogCount;
    private int inProgressCount;
    private int doneCount;
    private int defectCount;
    
    private Map<String, Integer> itemsByType;
    private Map<String, Integer> itemsByState;
    private Map<String, Double> velocityByPhase; // Mock example
}
