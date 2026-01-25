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
        // Each module can have its own messages.properties in resources/
        messageSource.setBasenames(
            "classpath:messages"  // be-macro-git bottleneck messages
        );
        
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        // Don't use code as default - let it fail if message not found
        messageSource.setUseCodeAsDefaultMessage(false);
        
        return messageSource;
    }
}
