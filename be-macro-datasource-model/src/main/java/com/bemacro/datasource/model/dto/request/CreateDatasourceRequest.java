package com.bemacro.datasource.model.dto.request;

import com.bemacro.datasource.model.dto.credentials.*;
import com.bemacro.datasource.model.enums.SCMType;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateDatasourceRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotNull(message = "SCM type is required")
    private SCMType scmType;

    @NotBlank(message = "URL is required")
    private String url;

    private String description;

    @NotNull(message = "Credentials are required")
    @Valid
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXTERNAL_PROPERTY, property = "scmType")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = GitHubCredentials.class, name = "GITHUB"),
            @JsonSubTypes.Type(value = GitLabCredentials.class, name = "GITLAB"),
            @JsonSubTypes.Type(value = BitbucketCredentials.class, name = "BITBUCKET"),
            @JsonSubTypes.Type(value = AzureDevOpsCredentials.class, name = "AZURE_DEVOPS")
    })
    private DatasourceCredentials credentials;
}
