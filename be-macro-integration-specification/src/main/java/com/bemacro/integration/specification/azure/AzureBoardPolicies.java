package com.bemacro.integration.specification.azure;

import com.bemacro.integration.core.infrastructure.engine.FetchPolicy;
import com.bemacro.integration.core.infrastructure.engine.PaginationType;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.presentation.model.specification.Project;

/**
 * FetchPolicy factories for Azure DevOps API endpoints.
 *
 * <p>Most Azure DevOps APIs return all results in a single response (no pagination needed).
 * Work item fetching uses WIQL + batch pattern (handled directly in AzureBoardService).
 * This class provides policies for endpoints where the engine can be used.
 */
public final class AzureBoardPolicies {

    private static final int DEFAULT_PAGE_SIZE = 100;

    private AzureBoardPolicies() {
    }

    public static FetchPolicy<Project> projects(String organization) {
        String url = AzureBoardEndpoint.PROJECTS.toUrl(organization);
        return new FetchPolicy<>(
                context -> url,
                PaginationType.OFFSET,
                DEFAULT_PAGE_SIZE,
                "value",
                context -> HeaderFactories.basicAuth(context.token()),
                (node, context) -> AzureBoardMappers.toProject(node, context.jsonParser()),
                null,
                null
        );
    }
}
