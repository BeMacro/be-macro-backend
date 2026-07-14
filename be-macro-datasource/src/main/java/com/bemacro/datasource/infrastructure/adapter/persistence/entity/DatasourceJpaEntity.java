package com.bemacro.datasource.infrastructure.adapter.persistence.entity;

import com.bemacro.datasource.infrastructure.adapter.persistence.entity.embeddable.UrlJpaEmbeddable;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "datasources")
public class DatasourceJpaEntity extends BaseEntity {

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "scm_type", nullable = false, length = 50)
    private SCMType scmType;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "url", nullable = true, length = 500))
    private UrlJpaEmbeddable url;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DatasourceStatus status = DatasourceStatus.ACTIVE;

    @Column(name = "credentials_json", columnDefinition = "text")
    @Convert(converter = com.bemacro.datasource.infrastructure.adapter.persistence.converter.EncryptedStringConverter.class)
    private String credentialsJson;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "addon_id", length = 50)
    private String addonId;

    // Getters and Setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SCMType getScmType() {
        return scmType;
    }

    public void setScmType(SCMType scmType) {
        this.scmType = scmType;
    }

    public UrlJpaEmbeddable getUrl() {
        return url;
    }

    public void setUrl(UrlJpaEmbeddable url) {
        this.url = url;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DatasourceStatus getStatus() {
        return status;
    }

    public void setStatus(DatasourceStatus status) {
        this.status = status;
    }

    public String getCredentialsJson() {
        return credentialsJson;
    }

    public void setCredentialsJson(String credentialsJson) {
        this.credentialsJson = credentialsJson;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
    }

    public void setLastSyncAt(Instant lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }

    public String getAddonId() {
        return addonId;
    }

    public void setAddonId(String addonId) {
        this.addonId = addonId;
    }
}