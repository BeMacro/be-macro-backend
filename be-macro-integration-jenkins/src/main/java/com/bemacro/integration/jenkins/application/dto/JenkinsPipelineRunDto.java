package com.bemacro.integration.jenkins.application.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for Jenkins Pipeline workflow API (wfapi) run responses.
 * Maps to the JSON returned by job/{jobName}/wfapi/runs endpoint.
 */
@Data
public class JenkinsPipelineRunDto {

    private String id;
    private String name;
    private String status;
    private long startTimeMillis;
    private long endTimeMillis;
    private long durationMillis;
    private List<JenkinsPipelineStageDto> stages;

    @Data
    public static class JenkinsPipelineStageDto {
        private String id;
        private String name;
        private String status;
        private long startTimeMillis;
        private long durationMillis;
    }
}
