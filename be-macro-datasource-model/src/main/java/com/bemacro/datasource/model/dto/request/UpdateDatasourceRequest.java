package com.bemacro.datasource.model.dto.request;

import com.bemacro.datasource.model.dto.credentials.*;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.URL;

@Data
@NoArgsConstructor
public class UpdateDatasourceRequest {

    @NotEmpty
    private String name;

    private String description;

    @NotEmpty
    @URL
    private String url;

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
