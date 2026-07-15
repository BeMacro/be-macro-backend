package com.bemacro.organization.presentation.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateTeamRequest {
    
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;
    
    @Pattern(regexp = "^[a-z0-9-]*$", message = "Slug can only contain lowercase letters, numbers, and hyphens")
    @Size(max = 50, message = "Slug must be at most 50 characters")
    private String slug;
    
    private Boolean isExternal;
    
    @Size(max = 100, message = "Vendor name must be at most 100 characters")
    private String vendorName;

    @Size(max = 255, message = "External reference ID must be at most 255 characters")
    private String externalReferenceId;

    @Size(max = 100, message = "Source must be at most 100 characters")
    private String source;
}
