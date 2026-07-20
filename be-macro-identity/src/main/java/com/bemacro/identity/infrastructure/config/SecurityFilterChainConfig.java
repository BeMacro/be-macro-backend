package com.bemacro.identity.infrastructure.config;

import com.bemacro.identity.infrastructure.adapter.web.JwtClaimMappingFilter;
import com.bemacro.identity.infrastructure.advice.IdentityAuthenticationEntryPoint;
import com.bemacro.identity.infrastructure.advice.IdentityAccessDeniedHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityFilterChainConfig {

    /**
     * SECURITY_MODE=permit-all disables ALL authentication/authorization on every
     * endpoint (intended for local dev only). There is currently no environment
     * (dev/staging/prod) concept in this codebase to hard-block this profile outside
     * non-production — until one exists, this loud startup warning is the guard: it
     * makes an accidental "SECURITY_MODE=permit-all" in a real deployment impossible
     * to miss in logs/alerting instead of silently running wide open.
     */
    @Bean
    @Profile("permit-all")
    public SecurityFilterChain permitAllFilterChain(HttpSecurity http) throws Exception {
        log.warn("=====================================================================");
        log.warn(" SECURITY_MODE=permit-all is ACTIVE — ALL endpoints are UNAUTHENTICATED.");
        log.warn(" This profile must never be used outside local development.");
        log.warn("=====================================================================");
        http
            .cors(cors -> {})
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .headers(headers -> headers
                .xssProtection(xss -> xss.disable())
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(opts -> {})
                .cacheControl(cache -> cache.disable())
            );
        return http.build();
    }

    @Bean
    @Profile("jwt")
    public SecurityFilterChain jwtFilterChain(
            HttpSecurity http,
            JwtClaimMappingFilter jwtClaimMappingFilter,
            IdentityAuthenticationEntryPoint authenticationEntryPoint,
            IdentityAccessDeniedHandler accessDeniedHandler) throws Exception {

        http
            .cors(cors -> {})
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/api/v1/authorization/simulate", "/api/v1/authorization/check",
                                 "/api/v1/authorization/explain").authenticated()
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )
            .addFilterBefore(jwtClaimMappingFilter, AnonymousAuthenticationFilter.class)
            .headers(headers -> headers
                .xssProtection(xss -> xss.disable())
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(opts -> {})
                .cacheControl(cache -> cache.disable())
            );

        return http.build();
    }
}