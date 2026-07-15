package com.bemacro.organization.presentation.request;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record UpdateScoreCardRequest(
    UUID teamId,
    Map<String, List<UUID>> selections
) {}
