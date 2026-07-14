package com.bemacro.dora.application.port.output;

import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;

import java.time.Instant;
import java.util.List;

public interface CicdIntegrationPort {

    TestConnectionResponse testConnection(TestConnectionRequest request);

    List<DeploymentResponse> fetchDeployments(
        String token, String url,
        String project,
        String environment,
        Instant since,
        Instant until
    );

    List<PipelineRunResponse> fetchPipelineRuns(
        String token, String url,
        String project,
        Instant since,
        Instant until
    );

    List<EnvironmentResponse> listEnvironments(
        String token, String url,
        String project
    );
}