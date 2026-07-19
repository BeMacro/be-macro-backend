package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.TeamScoreCardService;
import com.bemacro.organization.domain.entity.TeamScoreCard;
import com.bemacro.organization.presentation.dto.TeamScoreCardResponse;
import com.bemacro.organization.presentation.request.UpdateScoreCardRequest;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/scorecards")
@RequiredArgsConstructor
public class TeamScoreCardController {

    private final TeamScoreCardService scoreCardService;

    @PutMapping
    public ResponseEntity<ApiResponse<TeamScoreCardResponse>> update(@Valid @RequestBody UpdateScoreCardRequest request) {
        TeamScoreCard card = scoreCardService.createOrUpdate(request.teamId(), request.selections());
        return new ResponseEntity<>(ApiResponse.success(toResponse(card)), HttpStatus.OK);
    }

    @GetMapping("/team/{teamId}")
    public ApiResponse<TeamScoreCardResponse> getByTeam(@PathVariable UUID teamId) {
        return ApiResponse.success(toResponse(scoreCardService.findByTeamId(teamId)));
    }

    @PostMapping("/team/{teamId}/selections/{analysisType}")
    public ApiResponse<TeamScoreCardResponse> addSelections(
            @PathVariable UUID teamId,
            @PathVariable String analysisType,
            @Valid @RequestBody List<UUID> analysisIds) {
        TeamScoreCard card = scoreCardService.addSelections(teamId, analysisType, analysisIds);
        return ApiResponse.success(toResponse(card));
    }

    @DeleteMapping("/team/{teamId}/selections/{analysisType}")
    public ResponseEntity<Void> removeSelections(
            @PathVariable UUID teamId,
            @PathVariable String analysisType,
            @Valid @RequestBody List<UUID> analysisIds) {
        scoreCardService.removeSelections(teamId, analysisType, analysisIds);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/by-analysis")
    public ApiResponse<List<UUID>> findTeamsByAnalysis(
            @RequestParam String analysisType,
            @RequestParam UUID analysisId) {
        return ApiResponse.success(scoreCardService.findTeamsByAnalysis(analysisType, analysisId));
    }

    @DeleteMapping("/team/{teamId}")
    public ResponseEntity<Void> deleteByTeam(@PathVariable UUID teamId) {
        scoreCardService.deleteByTeamId(teamId);
        return ResponseEntity.noContent().build();
    }

    private TeamScoreCardResponse toResponse(TeamScoreCard card) {
        Map<String, List<UUID>> uuidSelections = card.getSelections().entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue().stream().map(UUID::fromString).toList()));
        return new TeamScoreCardResponse(card.getId(), card.getTeamId(), uuidSelections);
    }
}
