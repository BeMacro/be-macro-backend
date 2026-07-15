package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.TeamScoreCard;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamScoreCardRepository {

    TeamScoreCard save(TeamScoreCard scoreCard);

    Optional<TeamScoreCard> findByTeamId(UUID teamId);

    Optional<TeamScoreCard> findById(UUID id);

    void deleteByTeamId(UUID teamId);

    List<UUID> findTeamIdsByAnalysis(String analysisType, UUID analysisId);
}
