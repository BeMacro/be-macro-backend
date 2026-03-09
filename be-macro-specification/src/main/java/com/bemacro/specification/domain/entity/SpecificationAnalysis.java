package com.bemacro.specification.domain.entity;
import jakarta.persistence.*;
import lombok.*;
import com.bemacro.specification.model.enums.AnalysisStatus;
import java.time.Instant;
import java.util.UUID;
import java.util.List;
@Entity @Table(name = "spec_analysis")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SpecificationAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    @Enumerated(EnumType.STRING)
    private AnalysisStatus status;
    private Instant lastSyncAt;
    private Instant lastReanalysisAt;
    private Instant nextSyncAt;
    private Integer totalIssues;
    private Integer activeIssues;
    private String lastError;
    private UUID datasourceId;
    private String projectKey;
}
