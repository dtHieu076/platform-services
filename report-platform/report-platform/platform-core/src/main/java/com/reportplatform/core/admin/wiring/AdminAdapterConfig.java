package com.reportplatform.core.admin.wiring;

import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminReadModel;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.JwtIssuer;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.infrastructure.messaging.AdminEventPublisherAdapter;
import com.reportplatform.core.admin.infrastructure.persistence.repository.AdminRepositoryAdapter;
import com.reportplatform.core.admin.infrastructure.persistence.repository.AdminSpringDataRepository;
import com.reportplatform.core.admin.infrastructure.readmodel.AdminReadModelAdapter;
import com.reportplatform.core.admin.infrastructure.security.BCryptPasswordHasherAdapter;
import com.reportplatform.core.admin.infrastructure.security.JwtIssuerAdapter;
import com.reportplatform.core.platform.security.crypto.JwtTokenProvider;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
class AdminAdapterConfig {

    @Bean
    AdminRepository adminRepository(AdminSpringDataRepository springData) {
        return new AdminRepositoryAdapter(springData);
    }

    @Bean
    AdminReadModel adminReadModel(JdbcTemplate jdbc) {
        return new AdminReadModelAdapter(jdbc);
    }

    @Bean
    AdminEventPublisher adminEventPublisher(ApplicationEventPublisher springPub) {
        return new AdminEventPublisherAdapter(springPub);
    }

    @Bean
    PasswordHasher passwordHasher(PasswordEncoder encoder) {
        return new BCryptPasswordHasherAdapter(encoder);
    }

    @Bean
    JwtIssuer jwtIssuer(JwtTokenProvider provider) {
        return new JwtIssuerAdapter(provider);
    }
}
