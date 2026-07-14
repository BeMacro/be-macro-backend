package com.bemacro.git.application.dto;

/**
 * Application-visible subset of JGit analysis configuration.
 * <p>
 * The application layer must not depend on the infrastructure
 * {@code JGitConfiguration} Spring bean. This record carries only the values
 * the application services need; the infrastructure config bean exposes them via
 * {@code GitAnalysisConfigPort}.
 *
 * @param analysisFailureRatioThreshold commit-level failure ratio (0.0-1.0)
 *        above which a collection run is marked FAILED instead of publishing a
 *        false success signal.
 */
public record GitAnalysisProperties(double analysisFailureRatioThreshold) {
}