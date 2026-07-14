package com.bemacro.datasource.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "datasource_deletion_audit", indexes = {
        @Index(name = "idx_audit_deleted_datasource_id", columnList = "deleted_datasource_id"),
        @Index(name = "idx_audit_deleted_at", columnList = "deleted_at")
})
public class DatasourceDeletionAuditJpaEntity extends BaseEntity {

    /**
     * ID of the deleted datasource (for reference, even though datasource is deleted)
     */
    @Column(name = "deleted_datasource_id", nullable = false)
    private UUID deletedDatasourceId;

    /**
     * Name of the deleted datasource (snapshot at deletion time)
     */
    @Column(name = "deleted_datasource_name", nullable = false, length = 255)
    private String deletedDatasourceName;

    /**
     * SCM type of the deleted datasource
     */
    @Column(name = "scm_type", length = 50)
    private String scmType;

    /**
     * User who deleted the datasource
     */
    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    /**
     * User ID who deleted the datasource
     */
    @Column(name = "deleted_by_user_id")
    private UUID deletedByUserId;

    /**
     * Reason for deletion (optional)
     */
    @Column(name = "deletion_reason", length = 500)
    private String deletionReason;

    // Getters and Setters
    public UUID getDeletedDatasourceId() {
        return deletedDatasourceId;
    }

    public void setDeletedDatasourceId(UUID deletedDatasourceId) {
        this.deletedDatasourceId = deletedDatasourceId;
    }

    public String getDeletedDatasourceName() {
        return deletedDatasourceName;
    }

    public void setDeletedDatasourceName(String deletedDatasourceName) {
        this.deletedDatasourceName = deletedDatasourceName;
    }

    public String getScmType() {
        return scmType;
    }

    public void setScmType(String scmType) {
        this.scmType = scmType;
    }

    public String getDeletedBy() {
        return deletedBy;
    }

    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    public UUID getDeletedByUserId() {
        return deletedByUserId;
    }

    public void setDeletedByUserId(UUID deletedByUserId) {
        this.deletedByUserId = deletedByUserId;
    }

    public String getDeletionReason() {
        return deletionReason;
    }

    public void setDeletionReason(String deletionReason) {
        this.deletionReason = deletionReason;
    }
}