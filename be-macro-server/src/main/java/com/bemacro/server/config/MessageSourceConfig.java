package com.bemacro.server.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

/**
 * Configuration for loading i18n messages from all modules.
 * Spring Boot by default only loads messages from the main application module.
 * This config ensures messages from be-macro-git, be-macro-datasource, etc. are loaded.
 */
@Configuration
public class MessageSourceConfig {

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = 
            new ReloadableResourceBundleMessageSource();
        
        // Load messages from all modules
        // Each module has its own unique basename to avoid classpath conflicts.
        // When adding a new module with i18n, add its basename here.
        messageSource.setBasenames(
            "classpath:messages",                    // Server messages (default)
            "classpath:exception-messages",           // be-macro-exception
            "classpath:datasource-messages",          // be-macro-datasource
            "classpath:specification-messages",       // be-macro-specification
            "classpath:bottleneck-messages",          // be-macro-git (bottleneck rules)
            "classpath:organization-messages",        // be-macro-organization
            "classpath:integration-messages"          // be-macro-integration-core
        );
        
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        // Don't use code as default - let it fail if message not found
        messageSource.setUseCodeAsDefaultMessage(false);
        
        return messageSource;
    }
}
