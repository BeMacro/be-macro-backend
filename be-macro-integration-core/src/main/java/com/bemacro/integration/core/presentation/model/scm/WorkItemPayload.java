package com.bemacro.integration.core.presentation.model.scm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Carrier object for Work Item Payload from integrations.
 * Contains metadata for sync logic and the payload for storage.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkItemPayload {
    private String externalId;
    private String externalKey;
    private Instant updatedAt;
    private String rawJsonPayload;
}
