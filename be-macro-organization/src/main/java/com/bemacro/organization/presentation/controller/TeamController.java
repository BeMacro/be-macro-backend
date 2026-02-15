package com.bemacro.organization.presentation.controller;

import com.bemacro.organization.application.service.TeamService;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import com.bemacro.organization.presentation.dto.TeamResponse;
import com.bemacro.organization.presentation.mapper.TeamMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final TeamMapper teamMapper;

    @PostMapping
    public ResponseEntity<TeamResponse> create(@RequestBody CreateTeamRequest request) {
        Team team = teamService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(teamMapper.toResponse(team));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamResponse> getById(@PathVariable java.util.UUID id) {
        Team team = teamService.findById(id);
        return ResponseEntity.ok(teamMapper.toResponse(team));
    }

    @GetMapping("/organization/{organizationId}")
    public ResponseEntity<List<TeamResponse>> getByOrganization(@PathVariable java.util.UUID organizationId) {
        List<Team> teams = teamService.findByOrganizationId(organizationId);
        return ResponseEntity.ok(teamMapper.toResponseList(teams));
    }

    @GetMapping("/organization/{organizationId}/roots")
    public ResponseEntity<List<TeamResponse>> getRootTeams(@PathVariable java.util.UUID organizationId) {
        List<Team> teams = teamService.findRootTeams(organizationId);
        return ResponseEntity.ok(teamMapper.toResponseList(teams));
    }

    @GetMapping("/{parentId}/children")
    public ResponseEntity<List<TeamResponse>> getChildren(@PathVariable java.util.UUID parentId) {
        List<Team> teams = teamService.findChildren(parentId);
        return ResponseEntity.ok(teamMapper.toResponseList(teams));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamResponse> update(
        @PathVariable java.util.UUID id,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String slug,
        @RequestParam(required = false) Boolean isExternal,
        @RequestParam(required = false) String vendorName
    ) {
        Team team = teamService.update(id, name, slug, isExternal, vendorName);
        return ResponseEntity.ok(teamMapper.toResponse(team));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable java.util.UUID id) {
        teamService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
