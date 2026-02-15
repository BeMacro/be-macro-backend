package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.TeamMetricProviderService;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.presentation.dto.*;
import com.bemacro.organization.presentation.mapper.TeamMetricProviderMapper;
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
    public ResponseEntity<TeamMetricProviderResponse> create(
        @PathVariable UUID teamId,
        @RequestBody CreateTeamMetricProviderRequest request
    ) {
        TeamMetricProvider provider = service.create(teamId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(mapper.toResponse(provider));
    }

    @GetMapping
    public ResponseEntity<List<TeamMetricProviderResponse>> getByTeam(@PathVariable UUID teamId) {
        List<TeamMetricProvider> providers = service.findByTeamId(teamId);
        return ResponseEntity.ok(mapper.toResponseList(providers));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamMetricProviderResponse> getById(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        TeamMetricProvider provider = service.findById(id);
        return ResponseEntity.ok(mapper.toResponse(provider));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamMetricProviderResponse> update(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @RequestBody UpdateTeamMetricProviderRequest request
    ) {
        TeamMetricProvider provider = service.update(id, request.name(), request.enabled());
        return ResponseEntity.ok(mapper.toResponse(provider));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/sources")
    public ResponseEntity<TeamMetricSourceResponse> addSource(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @RequestBody AddMetricSourceRequest request
    ) {
        TeamMetricSource source = service.addSource(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(mapper.toSourceResponse(source));
    }

    @GetMapping("/{id}/sources")
    public ResponseEntity<List<TeamMetricSourceResponse>> getSources(
        @PathVariable UUID teamId,
        @PathVariable UUID id
    ) {
        List<TeamMetricSource> sources = service.findSourcesByProviderId(id);
        return ResponseEntity.ok(mapper.toSourceResponseList(sources));
    }

    @DeleteMapping("/{id}/sources/{sourceId}")
    public ResponseEntity<Void> removeSource(
        @PathVariable UUID teamId,
        @PathVariable UUID id,
        @PathVariable UUID sourceId
    ) {
        service.removeSource(id, sourceId);
        return ResponseEntity.noContent().build();
    }
}
