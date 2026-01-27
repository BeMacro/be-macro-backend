package com.bemacro.datasource.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Audit log for datasource deletions.
 * Records who deleted which datasource and when, even if the datasource itself is deleted.
 */
@Entity
@Table(name = "datasource_deletion_audit", indexes = {
        @Index(name = "idx_audit_deleted_datasource_id", columnList = "deleted_datasource_id"),
        @Index(name = "idx_audit_deleted_at", columnList = "deleted_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DatasourceDeletionAudit extends BaseEntity {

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
    private String integrationType;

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
}
