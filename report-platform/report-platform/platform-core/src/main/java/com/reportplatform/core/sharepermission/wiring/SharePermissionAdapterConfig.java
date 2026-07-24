package com.reportplatform.core.sharepermission.wiring;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.sharepermission.application.port.out.DefinitionOwnershipPort;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionReadModel;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.infrastructure.messaging.SharePermissionEventPublisherAdapter;
import com.reportplatform.core.sharepermission.infrastructure.ownership.DefinitionOwnershipAdapter;
import com.reportplatform.core.sharepermission.infrastructure.persistence.repository.SharePermissionRepositoryAdapter;
import com.reportplatform.core.sharepermission.infrastructure.persistence.repository.SharePermissionSpringDataRepository;
import com.reportplatform.core.sharepermission.infrastructure.readmodel.SharePermissionReadModelAdapter;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class SharePermissionAdapterConfig {

    @Bean
    SharePermissionRepository sharePermissionRepository(SharePermissionSpringDataRepository sd) {
        return new SharePermissionRepositoryAdapter(sd);
    }

    @Bean
    SharePermissionReadModel sharePermissionReadModel(JdbcTemplate jdbc) {
        return new SharePermissionReadModelAdapter(jdbc);
    }

    @Bean
    SharePermissionEventPublisher sharePermissionEventPublisher(ApplicationEventPublisher pub) {
        return new SharePermissionEventPublisherAdapter(pub);
    }

    @Bean
    DefinitionOwnershipPort definitionOwnershipPort(ReportDefinitionReadModel rdRm) {
        return new DefinitionOwnershipAdapter(rdRm);
    }
}
