package com.bemacro.ai.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "ai_organizations")
@Getter
@Setter
public class AiOrganization extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "external_id")
    private String externalId;
}
