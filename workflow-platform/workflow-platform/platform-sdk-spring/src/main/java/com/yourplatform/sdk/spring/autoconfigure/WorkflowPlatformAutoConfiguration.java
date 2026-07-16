package com.yourplatform.sdk.spring.autoconfigure;

import com.yourplatform.sdk.api.POJOValidator;
import com.yourplatform.sdk.client.WorkflowPlatformClient;
import com.yourplatform.sdk.client.WorkflowPlatformConfig;
import com.yourplatform.sdk.spring.logging.MdcCorrelationInterceptor;
import com.yourplatform.sdk.spring.tracing.OpenTelemetryIntegration;
import com.yourplatform.sdk.spring.tracing.TracingHttpInterceptor;
import com.yourplatform.sdk.spring.validation.JakartaValidatorAdapter;
import com.yourplatform.sdk.spring.worker.JobWorkerBeanPostProcessor;
import com.yourplatform.sdk.spring.worker.JobWorkerLifecycle;
import com.yourplatform.sdk.spring.worker.JobWorkerRegistry;
import com.yourplatform.sdk.transport.HttpInterceptor;
import com.yourplatform.sdk.transport.retry.RetryPolicy;
import com.yourplatform.sdk.worker.config.JobSourceMode;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * Root auto-configuration of the {@code platform-sdk-spring} module
 * (US-060).
 *
 * <p>
 * <b>Activation guard:</b> the whole configuration is gated by
 * {@code @ConditionalOnProperty(prefix = "workflow-platform", name = "url")}.
 * When a consumer application does not set {@code workflow-platform.url},
 * none of the beans below are created — Spring Boot proceeds as if the
 * SDK was not on the classpath, so a mis-configured deployment cannot
 * silently spin up workers pointed at nothing.
 *
 * <p>
 * <b>Override strategy:</b> every bean is guarded with
 * {@code @ConditionalOnMissingBean}, so consumers can override any part
 * of the wiring by declaring their own bean of the same type. Typical
 * targets are the {@code WorkflowPlatformConfig} (e.g. to pull the API
 * key from Vault) or the {@code WorkflowPlatformClient} itself (e.g. to
 * attach a mock in integration tests).
 *
 * <p>
 * <b>Namespace choice:</b> the prefix is {@code workflow-platform}
 * (not the generic {@code platform}) so a single service consuming
 * multiple SDK-style platforms — Workflow, Report, Notification, AI —
 * can bind each configuration without collision.
 */
@AutoConfiguration
@EnableConfigurationProperties(WorkflowPlatformProperties.class)
@ConditionalOnProperty(prefix = "workflow-platform", name = "url")
public class WorkflowPlatformAutoConfiguration {

    // -----------------------------------------------------------------
    // Config translation
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnMissingBean
    public WorkflowPlatformConfig workflowPlatformConfig(WorkflowPlatformProperties props) {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "workflow-platform.api-key is required when workflow-platform.url is set. "
                            + "Obtain a credential by calling "
                            + "POST /services/{id}/credentials on the Platform.");
        }
        RetryPolicy retryPolicy = RetryPolicy.builder()
                .maxAttempts(props.getRetry().getMaxAttempts())
                .initialBackoff(props.getRetry().getInitialBackoff())
                .multiplier(props.getRetry().getMultiplier())
                .maxBackoff(props.getRetry().getMaxBackoff())
                .jitter(props.getRetry().getJitter())
                .build();
        return WorkflowPlatformConfig.builder()
                .url(props.getUrl())
                .apiVersion(props.getApiVersion())
                .apiKey(props.getApiKey())
                .environment(props.getEnvironment())
                .defaultTimeout(props.getDefaultTimeout())
                .longPollTimeout(props.getLongPollTimeout())
                .retryPolicy(retryPolicy)
                .mode(JobSourceMode.fromString(props.getMode()))
                .build();
    }

    // -----------------------------------------------------------------
    // Core SDK client
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnMissingBean
    public WorkflowPlatformClient workflowPlatformClient(
            WorkflowPlatformConfig config,
            List<HttpInterceptor> interceptors) {
        // Spring auto-injects an empty list when no interceptors are
        // registered, so this remains safe in the minimal-classpath case.
        return new WorkflowPlatformClient(config, interceptors);
    }

    // -----------------------------------------------------------------
    // @JobWorker discovery & lifecycle
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnMissingBean
    public JobWorkerRegistry jobWorkerRegistry() {
        return new JobWorkerRegistry();
    }

    /**
     * Marked {@code static} on purpose. Spring instantiates
     * {@link org.springframework.beans.factory.config.BeanPostProcessor}
     * beans very early — before regular {@code @Bean} methods that use
     * {@code @Autowired} on the enclosing configuration class. A static
     * factory method sidesteps that ordering trap and lets us wire the
     * registry cleanly.
     */
    @Bean
    @ConditionalOnMissingBean
    public static JobWorkerBeanPostProcessor jobWorkerBeanPostProcessor(
            JobWorkerRegistry registry) {
        return new JobWorkerBeanPostProcessor(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public JobWorkerLifecycle jobWorkerLifecycle(JobWorkerRegistry registry,
            WorkflowPlatformClient client,
            WorkflowPlatformProperties properties) {
        return new JobWorkerLifecycle(registry, client, properties);
    }

    // -----------------------------------------------------------------
    // Logging bridge (always active - SLF4J is a mandatory dependency)
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnMissingBean
    public MdcCorrelationInterceptor mdcCorrelationInterceptor() {
        return MdcCorrelationInterceptor.create();
    }

    // -----------------------------------------------------------------
    // Bean Validation (only when Jakarta Validation is on the classpath)
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnClass(name = "jakarta.validation.Validator")
    @ConditionalOnMissingBean
    public JakartaValidatorAdapter jakartaValidatorAdapter(jakarta.validation.Validator validator) {
        return new JakartaValidatorAdapter(validator);
    }

    @Bean
    @ConditionalOnClass(name = "jakarta.validation.Validator")
    @ConditionalOnMissingBean(POJOValidator.class)
    public POJOValidator pojoValidator(JakartaValidatorAdapter adapter) {
        return adapter::validate;
    }

    // -----------------------------------------------------------------
    // OpenTelemetry tracing (only when OTel API is on the classpath)
    // -----------------------------------------------------------------

    @Bean
    @ConditionalOnClass(name = "io.opentelemetry.api.OpenTelemetry")
    @ConditionalOnMissingBean
    public OpenTelemetryIntegration openTelemetryIntegration(
            io.opentelemetry.api.OpenTelemetry openTelemetry) {
        return new OpenTelemetryIntegration(openTelemetry);
    }

    @Bean
    @ConditionalOnClass(name = "io.opentelemetry.api.OpenTelemetry")
    @ConditionalOnMissingBean(name = "tracingHttpInterceptor")
    public HttpInterceptor tracingHttpInterceptor(OpenTelemetryIntegration otel) {
        return new TracingHttpInterceptor(otel);
    }
}