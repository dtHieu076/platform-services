package com.workflowplatform.core.wiring;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.web.security.JwtAuthenticationFilter;
import com.workflowplatform.core.integration.infrastructure.web.security.ApiKeyAuthenticationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class ApplicationSecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtFilter,
            ApiKeyAuthenticationFilter apiKeyFilter
    ) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .authorizeHttpRequests(authorize ->
                        authorize.anyRequest().permitAll()
                )
                .addFilterBefore(
                        jwtFilter,
                        AnonymousAuthenticationFilter.class
                )
                .addFilterBefore(
                        apiKeyFilter,
                        AnonymousAuthenticationFilter.class
                )
                .build();
    }
}