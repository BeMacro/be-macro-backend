package com.bemacro.specification.domain.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name = "spec_items")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SpecificationItem {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String key;
    private String title;
    private String type;
    private String state;
    private String phase;
    private String assignee;
    private Double storyPoints;
    private Double cycleTimeDays;
    private Double leadTimeDays;
    private boolean defect;
    private String priority;
    private String webUrl;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
    private Integer regressionCount;
    private UUID analysisId;
}
