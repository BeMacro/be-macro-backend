package com.bemacro.integration.github.client;

import com.bemacro.integration.github.model.GitHubUser;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "github-api", url = "https://api.github.com")
public interface GitHubApiClient {

    @GetMapping("/user")
    GitHubUser getCurrentUser(@RequestHeader("Authorization") String token);
}
