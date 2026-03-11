package com.bemacro.integration.core.infrastructure.engine;

/**
 * Pagination strategies supported by the IntegrationEngine.
 */
public enum PaginationType {

    /** GitHub/GitLab style: ?page=N&per_page=X */
    PAGE,

    /** Bitbucket style: "next" URL from response body */
    CURSOR,

    /** Azure style: ?$skip=N&$top=X */
    OFFSET
}
