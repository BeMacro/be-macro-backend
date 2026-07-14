package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "team_ancestors",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"team_id", "ancestor_id"}))
@Getter
@Setter
public class TeamAncestorJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private TeamJpaEntity team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ancestor_id", nullable = false)
    private TeamJpaEntity ancestor;

    @Column(name = "depth", nullable = false)
    private Integer depth;

    @CreationTimestamp
    @Column(name = "created_at")
    private Instant createdAt;
}
