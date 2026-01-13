package com.bemacro.platform.datasource.dto.request;

import com.bemacro.platform.datasource.domain.enums.SCMType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

@Value
@Builder
@Jacksonized
public class CreateDatasourceRequest {

    @NotBlank(message = "Name is required")
    String name;

    @NotNull(message = "SCM Type is required")
    SCMType scmType;

    @NotBlank(message = "Connection URL is required")
    String connectionUrl;

    @NotNull(message = "Credentials are required")
    Map<String, String> credentials;

    boolean defaultDatasource;
}
