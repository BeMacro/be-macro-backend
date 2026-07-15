package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.TeamScoreCardRepository;
import com.bemacro.organization.domain.entity.TeamScoreCard;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamScoreCardService {

    private final TeamScoreCardRepository scoreCardRepository;

    public TeamScoreCard createOrUpdate(UUID teamId, Map<String, List<UUID>> selections) {
        Map<String, List<String>> stringSelections = selections.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue().stream().map(UUID::toString).toList()));

        TeamScoreCard card = scoreCardRepository.findByTeamId(teamId)
            .orElseGet(() -> {
                TeamScoreCard c = new TeamScoreCard();
                c.setTeamId(teamId);
                return c;
            });

        card.getSelections().putAll(stringSelections);
        return scoreCardRepository.save(card);
    }

    public TeamScoreCard addSelections(UUID teamId, String analysisType, List<UUID> analysisIds) {
        TeamScoreCard card = scoreCardRepository.findByTeamId(teamId)
            .orElseGet(() -> {
                TeamScoreCard c = new TeamScoreCard();
                c.setTeamId(teamId);
                return c;
            });

        List<String> existing = card.getSelections()
            .getOrDefault(analysisType, new ArrayList<>());
        Set<String> deduped = new HashSet<>(existing);
        analysisIds.stream().map(UUID::toString).forEach(deduped::add);
        card.getSelections().put(analysisType, new ArrayList<>(deduped));
        return scoreCardRepository.save(card);
    }

    public TeamScoreCard removeSelections(UUID teamId, String analysisType, List<UUID> analysisIds) {
        TeamScoreCard card = Assert.requirePresent(
            scoreCardRepository.findByTeamId(teamId),
            ErrorCode.NOT_FOUND, "organization.error.scorecardNotFound");

        List<String> existing = card.getSelections().getOrDefault(analysisType, new ArrayList<>());
        Set<String> toRemove = analysisIds.stream().map(UUID::toString).collect(Collectors.toSet());
        existing.removeAll(toRemove);
        if (existing.isEmpty()) {
            card.getSelections().remove(analysisType);
        } else {
            card.getSelections().put(analysisType, existing);
        }
        return scoreCardRepository.save(card);
    }

    @Transactional(readOnly = true)
    public TeamScoreCard findByTeamId(UUID teamId) {
        return Assert.requirePresent(
            scoreCardRepository.findByTeamId(teamId),
            ErrorCode.NOT_FOUND, "organization.error.scorecardNotFound");
    }

    @Transactional(readOnly = true)
    public List<UUID> findTeamsByAnalysis(String analysisType, UUID analysisId) {
        return scoreCardRepository.findTeamIdsByAnalysis(analysisType, analysisId);
    }

    public void deleteByTeamId(UUID teamId) {
        scoreCardRepository.deleteByTeamId(teamId);
    }
}
