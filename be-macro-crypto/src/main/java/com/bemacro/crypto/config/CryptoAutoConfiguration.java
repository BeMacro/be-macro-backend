package com.bemacro.crypto.config;

import com.bemacro.crypto.service.CryptoService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

/**
 * Auto-configuration for the crypto module.
 * Automatically configures encryption when this module is on the classpath.
 */
@AutoConfiguration
@EnableConfigurationProperties(CryptoProperties.class)
@ComponentScan(basePackages = "com.bemacro.crypto")
public class CryptoAutoConfiguration {

    @Bean
    public CryptoService cryptoService(CryptoProperties properties) {
        return new CryptoService(properties);
    }

    @Bean
    public CryptoServiceHolder cryptoServiceHolder(CryptoService cryptoService) {
        return new CryptoServiceHolder(cryptoService);
    }
}
