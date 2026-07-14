package com.bemacro.git.application.port.output;

import com.bemacro.git.application.dto.GitAnalysisProperties;

/**
 * Port exposing application-visible Git analysis configuration without coupling
 * the application layer to the infrastructure Spring config bean.
 */
public interface GitAnalysisConfigPort {

    GitAnalysisProperties getProperties();
}