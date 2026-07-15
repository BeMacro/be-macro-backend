package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "team_scorecards")
@Getter
@Setter
public class TeamScoreCardJpaEntity extends BaseEntity {

    @Column(name = "team_id", nullable = false, unique = true)
    private UUID teamId;

    @Column(name = "selections", columnDefinition = "jsonb")
    private String selections;
}
