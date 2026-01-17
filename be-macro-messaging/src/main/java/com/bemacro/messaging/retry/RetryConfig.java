package com.bemacro.messaging.retry;

import com.bemacro.messaging.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.interceptor.RetryOperationsInterceptor;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

@Configuration
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "bemacro.messaging.retry", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RetryConfig {

    private final MessagingProperties properties;

    @Bean
    public RetryTemplate retryTemplate() {
        MessagingProperties.Retry retryProps = properties.getRetry();

        RetryTemplate retryTemplate = new RetryTemplate();

        // Retry policy
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(retryProps.getMaxAttempts());
        retryTemplate.setRetryPolicy(retryPolicy);

        // Backoff policy (exponential)
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(retryProps.getInitialInterval());
        backOffPolicy.setMultiplier(retryProps.getMultiplier());
        backOffPolicy.setMaxInterval(retryProps.getMaxInterval());
        retryTemplate.setBackOffPolicy(backOffPolicy);

        log.info("Configured retry template: maxAttempts={}, initialInterval={}ms, multiplier={}, maxInterval={}ms",
                retryProps.getMaxAttempts(),
                retryProps.getInitialInterval(),
                retryProps.getMultiplier(),
                retryProps.getMaxInterval());

        return retryTemplate;
    }

    @Bean
    public RetryOperationsInterceptor retryInterceptor(RetryTemplate retryTemplate) {
        return RetryInterceptorBuilder.stateless()
                .retryOperations(retryTemplate)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }
}
