package com.bemacro.organization.presentation.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record TeamScoreCardResponse(
    UUID id,
    UUID teamId,
    Map<String, List<UUID>> selections
) {}
