package com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueTypeConfigJpaEmbeddable {

    @ElementCollection
    @CollectionTable(name = "issue_type_config_features", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> featureTypes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "issue_type_config_tasks", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> taskTypes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "issue_type_config_bugs", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "issue_type")
    @Builder.Default
    private List<String> bugTypes = new ArrayList<>();
}
