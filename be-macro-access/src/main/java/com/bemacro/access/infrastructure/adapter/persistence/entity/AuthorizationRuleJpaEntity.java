package com.bemacro.access.infrastructure.adapter.persistence.entity;

import com.bemacro.access.domain.enums.RuleEffect;
import com.bemacro.common.enums.EntityStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "authorization_rules")
@Getter
@Setter
public class AuthorizationRuleJpaEntity extends BaseEntity {

    @Column(name = "policy_set_id", nullable = false)
    private UUID policySetId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "capability_id", nullable = false)
    private UUID capabilityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "effect", nullable = false)
    private RuleEffect effect;

    @Column(name = "priority")
    private int priority;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "condition_tree", columnDefinition = "jsonb")
    private String conditionTree;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EntityStatus status = EntityStatus.DRAFT;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "published_by")
    private UUID publishedBy;

    @Column(name = "published_at")
    private Instant publishedAt;
}
