package com.bemacro.integration.jenkins.application.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for Jenkins changeSet in build responses.
 * Represents the SCM changes associated with a build.
 */
@Data
public class JenkinsChangeSetDto {

    private List<JenkinsChangeSetItemDto> items;

    @Data
    public static class JenkinsChangeSetItemDto {
        private String commitId;
        private String msg;
        private String author;
        private long timestamp;
    }
}
