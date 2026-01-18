package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.InternalSeverity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO for defect configuration (bug types and severity mapping).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DefectConfigDto {

    private List<String> bugTypes;

    private String severityFieldId;

    private Map<String, InternalSeverity> severityValueMap;
}
