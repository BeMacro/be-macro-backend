package com.bemacro.integration.bitbucket.presentation.controller;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for Bitbucket integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/bitbucket")
@RequiredArgsConstructor
public class BitbucketController {

    private final BitbucketService bitbucketService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return bitbucketService.testConnection(request);
    }
}
