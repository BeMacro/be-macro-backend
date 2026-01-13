package com.bemacro.platform.datasource.domain.entity;

import com.bemacro.domain.entity.SoftDeletableEntity;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.platform.datasource.domain.enums.DatasourceStatus;
import com.bemacro.platform.datasource.domain.enums.SCMType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "datasources", uniqueConstraints = @UniqueConstraint(columnNames = { "name", "scm_type", "enabled" }))
@Getter
@Setter
public class Datasource extends SoftDeletableEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "scm_type", nullable = false, length = 50)
    private SCMType scmType;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "connection_url"))
    private Url connectionUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DatasourceStatus status = DatasourceStatus.ACTIVE;

    @Column(name = "default_datasource")
    private Boolean defaultDatasource = false;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    // Credentials will be stored securely (Phase 6), for now simplified as a JSON
    // blob or similar if needed,
    // but typically we might separate secure credentials.
    // For MVP, we'll store basic auth details or token references.
    // Let's use a simpler approach for now: a map in a separate table or just
    // embedded if we assume encryption later.
    // We will just store the token encrypted later. For now, let's keep it simple.

    // IMPORTANT: For security, we should NOT store raw tokens in the entity if
    // possible,
    // but for MVP Phase 2 we need to store them somewhere.
    // We'll add a 'credentials' field which is a JSON string for now (encrypted in
    // Phase 6).

    @Column(name = "credentials", columnDefinition = "text")
    private String credentialsJson;
}
