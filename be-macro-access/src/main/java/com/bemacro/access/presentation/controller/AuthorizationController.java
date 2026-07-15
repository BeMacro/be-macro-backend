package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.presentation.dto.AuthorizationDecisionResponse;
import com.bemacro.access.presentation.request.AuthorizationRequest;
import com.bemacro.common.model.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/authorization")
@RequiredArgsConstructor
public class AuthorizationController {

    private final AuthorizationService authorizationService;

    @PostMapping("/check")
    public ApiResponse<AuthorizationDecisionResponse> check(@RequestBody AuthorizationRequest request) {
        AuthorizationDecision decision = authorizationService.check(
                request.capabilityKey(), request.userId(), request.organizationId(), request.teamId(), request.moduleType());
        return ApiResponse.success(toResponse(decision));
    }

    @PostMapping("/simulate")
    public ApiResponse<AuthorizationDecisionResponse> simulate(@RequestBody AuthorizationRequest request) {
        AuthorizationDecision decision = authorizationService.simulate(
                request.capabilityKey(), request.userId(), request.organizationId(), request.teamId(), request.moduleType());
        return ApiResponse.success(toResponse(decision));
    }

    @PostMapping("/explain")
    public ApiResponse<AuthorizationDecisionResponse> explain(@RequestBody AuthorizationRequest request) {
        AuthorizationDecision decision = authorizationService.check(
                request.capabilityKey(), request.userId(), request.organizationId(), request.teamId(), request.moduleType());
        return ApiResponse.success(toResponse(decision));
    }

    private AuthorizationDecisionResponse toResponse(AuthorizationDecision decision) {
        return new AuthorizationDecisionResponse(
                decision.isAllowed(),
                decision.getMatchedRoleName(),
                decision.getMatchedScope(),
                decision.getInheritedFromTeamId(),
                decision.getReason()
        );
    }
}
