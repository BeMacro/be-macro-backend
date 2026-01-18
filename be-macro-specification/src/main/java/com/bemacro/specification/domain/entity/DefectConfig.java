package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.InternalSeverity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Embeddable for defect configuration (bug types and severity mapping).
 */
@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DefectConfig {

    @ElementCollection
    @CollectionTable(name = "defect_config_bug_types", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "bug_type")
    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();

    @Column(name = "severity_field_id")
    private String severityFieldId;

    @ElementCollection
    @CollectionTable(name = "defect_config_severity_map", joinColumns = @JoinColumn(name = "analysis_id"))
    @MapKeyColumn(name = "source_value")
    @Column(name = "internal_severity")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Map<String, InternalSeverity> severityValueMap = new HashMap<>();
}
