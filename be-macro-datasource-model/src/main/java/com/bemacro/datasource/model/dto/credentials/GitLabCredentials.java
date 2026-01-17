package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GitLabCredentials implements DatasourceCredentials {

    @NotBlank(message = "Token is required for GitLab")
    private String token;
}
