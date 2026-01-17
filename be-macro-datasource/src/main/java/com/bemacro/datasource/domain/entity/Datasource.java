package com.bemacro.datasource.domain.entity;

import com.bemacro.crypto.converter.EncryptedStringConverter;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.domain.entity.SoftDeletableEntity;
import com.bemacro.domain.valueobject.Url;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "datasources")
@Getter
@Setter
public class Datasource extends SoftDeletableEntity {

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "scm_type", nullable = false, length = 50)
    private SCMType scmType;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "url", nullable = false, length = 500))
    private Url url;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DatasourceStatus status = DatasourceStatus.ACTIVE;

    @Column(name = "credentials_json", columnDefinition = "text")
    @Convert(converter = EncryptedStringConverter.class)
    private String credentialsJson;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "addon_id", length = 50)
    private String addonId;
}
