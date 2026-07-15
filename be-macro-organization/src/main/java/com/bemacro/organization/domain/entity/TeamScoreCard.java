package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
public class TeamScoreCard {

    private UUID id;
    private UUID teamId;
    private Map<String, List<String>> selections = new HashMap<>();
}
