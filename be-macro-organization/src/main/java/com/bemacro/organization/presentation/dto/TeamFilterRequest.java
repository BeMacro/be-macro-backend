package com.bemacro.organization.presentation.dto;

import com.bemacro.common.filter.BaseFilterRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = true)
public class TeamFilterRequest extends BaseFilterRequest {

    private String search;
    private UUID levelId;
    private Boolean isExternal;

    public TeamFilterRequest() {
        setSortBy("name");
        setSortDirection("ASC");
    }
}
