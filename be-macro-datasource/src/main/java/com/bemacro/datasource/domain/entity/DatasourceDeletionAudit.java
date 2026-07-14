package com.bemacro.datasource.domain.entity;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Audit log for datasource deletions.
 * Records who deleted which datasource and when, even if the datasource itself is deleted.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DatasourceDeletionAudit {

    private UUID id;
    private Instant createdAt;
    private Instant lastModifiedAt;
    private Long version;

    /**
     * ID of the deleted datasource (for reference, even though datasource is deleted)
     */
    private UUID deletedDatasourceId;

    /**
     * Name of the deleted datasource (snapshot at deletion time)
     */
    private String deletedDatasourceName;

    /**
     * SCM type of the deleted datasource
     */
    private String scmType;

    /**
     * User who deleted the datasource
     */
    private String deletedBy;

    /**
     * User ID who deleted the datasource
     */
    private UUID deletedByUserId;

    /**
     * Reason for deletion (optional)
     */
    private String deletionReason;
}