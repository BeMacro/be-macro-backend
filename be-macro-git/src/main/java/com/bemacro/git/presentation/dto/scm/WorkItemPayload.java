package com.bemacro.git.presentation.dto.scm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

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
