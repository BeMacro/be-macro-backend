package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.PhaseType;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfig {

    private UUID id;

    private PhaseType phaseType;

    private String name;

    private Integer sortOrder;

    @Builder.Default
    private List<String> activeStatuses = new ArrayList<>();

    @Builder.Default
    private List<String> waitStatuses = new ArrayList<>();

    private String color;

    public List<String> getAllStatuses() {
        List<String> all = new ArrayList<>(activeStatuses);
        all.addAll(waitStatuses);
        return all;
    }
}
