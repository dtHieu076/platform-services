package com.workflowplatform.core.identityaccess.authentication.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AuthenticationSessionProperties.class)
public class AuthenticationConfig {}
