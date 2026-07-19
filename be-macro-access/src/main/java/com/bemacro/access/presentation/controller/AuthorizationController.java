package com.bemacro.access.presentation.controller;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.presentation.dto.AuthorizationDecisionResponse;
import com.bemacro.access.presentation.request.AuthorizationRequest;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/authorization")
@RequiredArgsConstructor
public class AuthorizationController {

    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/my-permissions")
    public ApiResponse<Set<String>> myPermissions() {
        CurrentUser currentUser = Assert.requirePresent(currentUserProvider.getCurrentUser(), ErrorCode.UNAUTHORIZED, "error.authenticationRequired");
        Set<String> capabilityKeys = authorizationService.myPermissions(currentUser.getId(), currentUser.getActiveOrganizationId());
        return ApiResponse.success(capabilityKeys);
    }

    @PostMapping("/check")
    @RequirePermission("access.permission.check")
    public ApiResponse<AuthorizationDecisionResponse> check(@Valid @RequestBody AuthorizationRequest request) {
        AuthorizationDecision decision = authorizationService.check(
                request.capabilityKey(), request.userId(), request.organizationId(), request.teamId(), request.moduleType());
        return ApiResponse.success(toResponse(decision));
    }

    @PostMapping("/simulate")
    @RequirePermission("access.permission.check")
    public ApiResponse<AuthorizationDecisionResponse> simulate(@Valid @RequestBody AuthorizationRequest request) {
        AuthorizationDecision decision = authorizationService.simulate(
                request.capabilityKey(), request.userId(), request.organizationId(), request.teamId(), request.moduleType());
        return ApiResponse.success(toResponse(decision));
    }

    @PostMapping("/explain")
    @RequirePermission("access.permission.check")
    public ApiResponse<AuthorizationDecisionResponse> explain(@Valid @RequestBody AuthorizationRequest request) {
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
