package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "external_identities",
       uniqueConstraints = @UniqueConstraint(columnNames = {"provider_type", "external_subject"}))
@Getter
@Setter
public class ExternalIdentityJpaEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;

    @Column(name = "provider_type", nullable = false)
    private String providerType;

    @Column(name = "external_subject", nullable = false)
    private String externalSubject;
}

