package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.InternalSeverity;
import lombok.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Embeddable for defect configuration (bug types and severity mapping).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DefectConfig {

    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();

    private String severityFieldId;

    @Builder.Default
    private Map<String, InternalSeverity> severityValueMap = new HashMap<>();
}
