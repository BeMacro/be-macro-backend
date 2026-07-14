package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;

@FunctionalInterface
public interface SessionFactory {
    RepositorySession.SessionHandle create(String repositoryUrl, String authToken) throws RepositoryCloneException;
}
