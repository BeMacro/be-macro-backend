package com.bemacro.datasource.model.dto.credentials;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BitbucketCredentials implements DatasourceCredentials {

    @NotBlank(message = "Username is required for Bitbucket")
    private String username;

    @NotBlank(message = "App Password is required for Bitbucket")
    private String appPassword;
}
