package com.bemacro.integration.github.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GitHubUser {
    String login;
    long id;
    @JsonProperty("avatar_url")
    String avatarUrl;
    String name;
    @JsonProperty("html_url")
    String htmlUrl;
}
