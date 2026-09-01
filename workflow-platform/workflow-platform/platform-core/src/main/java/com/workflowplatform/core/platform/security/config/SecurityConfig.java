package com.workflowplatform.core.platform.security.config;

import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtServiceImpl;
import com.workflowplatform.core.platform.security.authorization.ScopeGuard;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import com.workflowplatform.core.platform.security.crypto.EncryptionServiceImpl;
import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import com.workflowplatform.core.platform.security.crypto.HmacSignerImpl;
import com.workflowplatform.core.platform.security.token.SecureTokenGenerator;
import com.workflowplatform.core.platform.security.token.SecureTokenGeneratorImpl;
import com.workflowplatform.core.shared.application.security.ActorContextPort;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityContextActorWriter securityContextActorWriter() {
        return new SecurityContextActorWriter();
    }

    @Bean
    ScopeGuard scopeGuard(ActorContextPort actorContext) {
        return new ScopeGuard(actorContext);
    }

    @Bean
    JwtService jwtService(
            @Value("${platform.security.jwt.secret}")
            String jwtSecret
    ) {
        return new JwtServiceImpl(jwtSecret);
    }

    @Bean
    EncryptionService encryptionService() {
        return new EncryptionServiceImpl();
    }

    @Bean
    HmacSigner hmacSigner() {
        return new HmacSignerImpl();
    }

    @Bean
    SecureTokenGenerator secureTokenGenerator() {
        return new SecureTokenGeneratorImpl();
    }
}