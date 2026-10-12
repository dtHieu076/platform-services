package com.workflowplatform.core.wiring;

import com.workflowplatform.core.identityaccess.authentication.web.JwtAuthenticationFilter;
import com.workflowplatform.core.integration.web.ApiKeyAuthenticationFilter;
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
      HttpSecurity http, JwtAuthenticationFilter jwtFilter, ApiKeyAuthenticationFilter apiKeyFilter)
      throws Exception {

    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
        .addFilterBefore(jwtFilter, AnonymousAuthenticationFilter.class)
        .addFilterBefore(apiKeyFilter, AnonymousAuthenticationFilter.class)
        .build();
  }
}
