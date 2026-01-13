package com.bemacro.datasource.model.dto.request;

import com.bemacro.datasource.model.enums.SCMType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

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
    private Map<String, String> credentials;
}
