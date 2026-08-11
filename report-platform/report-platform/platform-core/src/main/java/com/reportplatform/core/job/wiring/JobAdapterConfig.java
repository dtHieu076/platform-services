// platform-core/src/main/java/com/reportplatform/core/job/wiring/JobAdapterConfig.java
package com.reportplatform.core.job.wiring;

import com.reportplatform.core.consumer.application.port.in.GetConsumerUseCase;
import com.reportplatform.core.incomingdata.application.port.in.ClaimIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.in.MarkConsumedUseCase;
import com.reportplatform.core.job.application.port.out.*;
import com.reportplatform.core.job.infrastructure.config.PlatformConfigTimeoutAdapter;
import com.reportplatform.core.job.infrastructure.dependency.ReportJobTenantDependencyContributor;
import com.reportplatform.core.job.infrastructure.incomingdata.IncomingDataClaimAdapter;
import com.reportplatform.core.job.infrastructure.lookup.ReportDefinitionLookupAdapter;
import com.reportplatform.core.job.infrastructure.messaging.JobEventPublisherAdapter;
import com.reportplatform.core.job.infrastructure.messaging.KafkaAsyncDispatcherAdapter;
import com.reportplatform.core.job.infrastructure.permission.PermissionCheckAdapter;
import com.reportplatform.core.job.infrastructure.persistence.repository.*;
import com.reportplatform.core.job.infrastructure.quota.RedisQuotaAdapter;
import com.reportplatform.core.job.infrastructure.readmodel.ReportJobReadModelAdapter;
import com.reportplatform.core.job.infrastructure.render.JasperRenderEngineAdapter;
import com.reportplatform.core.job.infrastructure.storage.S3DownloadUrlAdapter;
import com.reportplatform.core.job.infrastructure.storage.S3ReportStorageAdapter;
import com.reportplatform.core.job.infrastructure.webhook.WebhookDeliveryAdapter;
import com.reportplatform.core.platform.cache.redis.RedisTemplateWrapper;
import com.reportplatform.core.platform.jasper.JasperCompileService;
import com.reportplatform.core.platform.jasper.JasperExportService;
import com.reportplatform.core.platform.jasper.JasperFillService;
import com.reportplatform.core.platform.messaging.kafka.KafkaTemplateWrapper;
import com.reportplatform.core.platform.storage.S3StorageClient;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.sharepermission.application.port.in.CheckPermissionUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.http.HttpClient;

/**
 * Wiring các adapter của job.
 */
@Configuration
class JobAdapterConfig {

    // ---- Repositories ----
    @Bean
    ReportJobRepository reportJobRepository(ReportJobSpringDataRepository sd) {
        return new ReportJobRepositoryAdapter(sd);
    }

    @Bean
    ReportResultRepository reportResultRepository(ReportResultSpringDataRepository sd) {
        return new ReportResultRepositoryAdapter(sd);
    }

    @Bean
    DeadLetterRepository deadLetterRepository(DeadLetterSpringDataRepository sd) {
        return new DeadLetterRepositoryAdapter(sd);
    }

    // ---- ReadModel ----
    @Bean
    ReportJobReadModel reportJobReadModel(JdbcTemplate jdbc) {
        return new ReportJobReadModelAdapter(jdbc);
    }

    // ---- Event publisher ----
    @Bean
    JobEventPublisher jobEventPublisher(ApplicationEventPublisher pub) {
        return new JobEventPublisherAdapter(pub);
    }

    // ---- Cross-feature adapters ----
    @Bean
    ReportDefinitionLookupPort reportDefinitionLookupPort(ReportDefinitionReadModel rm) {
        return new ReportDefinitionLookupAdapter(rm);
    }

    @Bean
    PermissionCheckPort permissionCheckPort(CheckPermissionUseCase checkPermissionUseCase) {
        return new PermissionCheckAdapter(checkPermissionUseCase);
    }

    @Bean
    IncomingDataClaimPort incomingDataClaimPort(ClaimIncomingDataUseCase claim,
                                                MarkConsumedUseCase markConsumed) {
        return new IncomingDataClaimAdapter(claim, markConsumed);
    }

    // ---- Technical adapters ----
    @Bean
    RenderEnginePort renderEnginePort(JasperCompileService compile,
                                      JasperFillService fill,
                                      JasperExportService export) {
        return new JasperRenderEngineAdapter(compile, fill, export);
    }

    @Bean
    ReportStoragePort reportStoragePort(S3StorageClient client) {
        return new S3ReportStorageAdapter(client);
    }

    @Bean
    DownloadUrlPort downloadUrlPort(S3StorageClient client) {
        return new S3DownloadUrlAdapter(client);
    }

    @Bean
    AsyncDispatcherPort asyncDispatcherPort(KafkaTemplateWrapper kafka) {
        return new KafkaAsyncDispatcherAdapter(kafka);
    }

    @Bean
    WebhookDeliveryPort webhookDeliveryPort(GetConsumerUseCase getConsumerUseCase,
                                            HttpClient platformHttpClient) {
        return new WebhookDeliveryAdapter(getConsumerUseCase, platformHttpClient);
    }

    @Bean
    QuotaPort quotaPort(RedisTemplateWrapper redis) {
        return new RedisQuotaAdapter(redis);
    }

    @Bean
    RenderTimeoutProvider renderTimeoutProvider(GetConfigUseCase getConfigUseCase) {
        return new PlatformConfigTimeoutAdapter(getConfigUseCase);
    }

    @Bean
    TenantDependencyContributor reportJobTenantDependencyContributor(
            ReportJobSpringDataRepository sd) {
        return new ReportJobTenantDependencyContributor(sd);
    }
}