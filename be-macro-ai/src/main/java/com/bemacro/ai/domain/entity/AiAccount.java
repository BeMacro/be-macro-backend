package com.bemacro.ai.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ai_accounts")
@Getter
@Setter
public class AiAccount extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "organization_id", nullable = false)
    private AiOrganization organization;

    @Column(nullable = false)
    private String email;

    @Column
    private String name;

    @Column(name = "external_id")
    private String externalId;
}
