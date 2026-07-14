package com.bemacro.datasource.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "bemacro.crypto")
public record CryptoProperties(
        @NotBlank(message = "bemacro.crypto.secret-key must not be blank")
        String secretKey,

        @NotBlank(message = "bemacro.crypto.salt must not be blank")
        String salt
) {
}
