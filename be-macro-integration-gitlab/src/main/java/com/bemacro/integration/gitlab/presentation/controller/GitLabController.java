package com.bemacro.integration.gitlab.presentation.controller;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.gitlab.application.service.GitLabService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for GitLab integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/gitlab")
@RequiredArgsConstructor
public class GitLabController {

    private final GitLabService gitLabService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return gitLabService.testConnection(request);
    }
}
