package com.bemacro.specification.presentation.controller;

import com.bemacro.integration.core.model.specification.Board;
import com.bemacro.integration.core.model.specification.BoardConfig;
import com.bemacro.integration.core.model.specification.Project;
import com.bemacro.specification.application.service.SpecificationDiscoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for specification/board discovery (wizard: projects, boards, board config).
 * Belongs to specification module only. Source code discovery (repos, commits, PRs)
 * is under server/git and uses ScmIntegrationPort / integration DTOs.
 */
@RestController
@RequestMapping("/api/v1/specification-discovery")
@RequiredArgsConstructor
public class SpecificationDiscoveryController {

    private final SpecificationDiscoveryService discoveryService;

    @GetMapping("/{datasourceId}/projects")
    public ResponseEntity<List<Project>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ResponseEntity.ok(discoveryService.listProjects(datasourceId, query));
    }

    @GetMapping("/{datasourceId}/boards")
    public ResponseEntity<List<Board>> listBoards(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ResponseEntity.ok(discoveryService.listBoards(datasourceId, query));
    }

    @GetMapping("/{datasourceId}/boards/{boardId}/configuration")
    public ResponseEntity<BoardConfig> getBoardConfiguration(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId) {
        return ResponseEntity.ok(discoveryService.getBoardConfiguration(datasourceId, boardId));
    }
}
