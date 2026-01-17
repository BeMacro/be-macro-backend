package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GitHubCredentials implements DatasourceCredentials {

    @NotBlank(message = "Token is required for GitHub")
    private String token;
}
