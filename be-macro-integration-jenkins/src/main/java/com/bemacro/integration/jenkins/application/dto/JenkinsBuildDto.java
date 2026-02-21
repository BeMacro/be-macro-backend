package com.bemacro.integration.jenkins.application.dto;

import lombok.Data;

/**
 * DTO for Jenkins build responses.
 * Maps to the JSON returned by Jenkins job/api/json endpoint.
 *
 * Jenkins build result values: SUCCESS, FAILURE, UNSTABLE, ABORTED, null (in-progress).
 * Timestamp is Unix epoch millis. Duration is in milliseconds.
 */
@Data
public class JenkinsBuildDto {

    private int number;
    private String result;
    private long timestamp;
    private long duration;
    private String displayName;
    private String url;
    private JenkinsChangeSetDto changeSet;
}
