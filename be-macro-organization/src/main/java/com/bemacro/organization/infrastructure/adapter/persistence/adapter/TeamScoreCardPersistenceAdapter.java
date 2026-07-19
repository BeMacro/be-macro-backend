package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.TeamScoreCardRepository;
import com.bemacro.organization.domain.entity.TeamScoreCard;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamScoreCardJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamScoreCardJpaRepository;
import com.bemacro.organization.infrastructure.adapter.persistence.specification.TeamScoreCardSpecificationFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class TeamScoreCardPersistenceAdapter implements TeamScoreCardRepository {

    private final TeamScoreCardJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    @Override
    public TeamScoreCard save(TeamScoreCard scoreCard) {
        TeamScoreCardJpaEntity entity = toJpaEntity(scoreCard);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<TeamScoreCard> findByTeamId(UUID teamId) {
        return jpaRepository.findByTeamId(teamId).map(this::toDomain);
    }

    @Override
    public Optional<TeamScoreCard> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public void deleteByTeamId(UUID teamId) {
        jpaRepository.deleteByTeamId(teamId);
    }

    @Override
    public List<UUID> findTeamIdsByAnalysis(String analysisType, UUID analysisId) {
        var spec = TeamScoreCardSpecificationFactory.hasAnalysisSelection(analysisType, analysisId);
        if (spec == null) {
            return List.of();
        }
        return jpaRepository.findAll(spec).stream()
                .map(TeamScoreCardJpaEntity::getTeamId)
                .toList();
    }

    private TeamScoreCard toDomain(TeamScoreCardJpaEntity entity) {
        TeamScoreCard card = new TeamScoreCard();
        card.setId(entity.getId());
        card.setTeamId(entity.getTeamId());
        if (Objects.nonNull(entity.getSelections())) {
            try {
                Map<String, List<String>> map = objectMapper.readValue(
                    entity.getSelections(), new TypeReference<>() {});
                card.setSelections(map);
            } catch (JsonProcessingException e) {
                card.setSelections(new HashMap<>());
            }
        }
        return card;
    }

    private TeamScoreCardJpaEntity toJpaEntity(TeamScoreCard domain) {
        TeamScoreCardJpaEntity entity = new TeamScoreCardJpaEntity();
        entity.setId(domain.getId());
        entity.setTeamId(domain.getTeamId());
        try {
            entity.setSelections(objectMapper.writeValueAsString(domain.getSelections()));
        } catch (JsonProcessingException e) {
            entity.setSelections("{}");
        }
        return entity;
    }
}
