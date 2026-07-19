package com.bemacro.organization.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.service.TeamMetricProviderService;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.presentation.dto.*;
import com.bemacro.organization.presentation.mapper.TeamMetricProviderMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/teams/{teamId}/metric-providers")
@RequiredArgsConstructor
public class TeamMetricProviderController {

    private final TeamMetricProviderService service;
    private final TeamMetricProviderMapper mapper;

    @PostMapping
    @RequirePermission("team.metric_provider.manage")
    public ResponseEntity<ApiResponse<TeamMetricProviderResponse>> create(
        @PathVariable UUID teamId,
        @Valid @RequestBody CreateTeamMetricProviderRequest request
    ) {
        TeamMetricProvider provider = service.create(teamId, request);
        return new ResponseEntity<>(ApiResponse.success(mapper.toResponse(provider)), HttpStatus.CREATED);
    }

    @GetMapping
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamMetricProviderResponse>> getByTeam(@PathVariable UUID teamId) {
        List<TeamMetricProvider> providers = service.findByTeamId(teamId);
        return ApiResponse.success(mapper.toResponseList(providers));
    }

    @GetMapping("/{id}")
    @RequirePermission("team.metric.read")
    public ApiResponse<TeamMetricProviderResponse> getById(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        TeamMetricProvider provider = service.findById(id);
        return ApiResponse.success(mapper.toResponse(provider));
    }

    @PutMapping("/{id}")
    @RequirePermission("team.metric_provider.manage")
    public ApiResponse<TeamMetricProviderResponse> update(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @Valid @RequestBody UpdateTeamMetricProviderRequest request
    ) {
        TeamMetricProvider provider = service.update(id, request.name(), request.enabled());
        return ApiResponse.success(mapper.toResponse(provider));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("team.metric_provider.manage")
    public ResponseEntity<Void> delete(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/sources")
    @RequirePermission("team.metric_provider.manage")
    public ResponseEntity<ApiResponse<TeamMetricSourceResponse>> addSource(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @Valid @RequestBody AddMetricSourceRequest request
    ) {
        TeamMetricSource source = service.addSource(id, request);
        return new ResponseEntity<>(ApiResponse.success(mapper.toSourceResponse(source)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}/sources")
    @RequirePermission("team.metric.read")
    public ApiResponse<List<TeamMetricSourceResponse>> getSources(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        List<TeamMetricSource> sources = service.findSourcesByProviderId(id);
        return ApiResponse.success(mapper.toSourceResponseList(sources));
    }

    @DeleteMapping("/{id}/sources/{sourceId}")
    @RequirePermission("team.metric_provider.manage")
    public ResponseEntity<Void> removeSource(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @PathVariable UUID sourceId
    ) {
        service.removeSource(id, sourceId);
        return ResponseEntity.noContent().build();
    }
}
