package com.workflowplatform.sdk.spring.autoconfigure;

import com.workflowplatform.sdk.api.POJOValidator;
import com.workflowplatform.sdk.client.WorkflowPlatformClient;
import com.workflowplatform.sdk.client.WorkflowPlatformConfig;
import com.workflowplatform.sdk.spring.logging.MdcCorrelationInterceptor;
import com.workflowplatform.sdk.spring.worker.JobWorkerBeanPostProcessor;
import com.workflowplatform.sdk.spring.worker.JobWorkerLifecycle;
import com.workflowplatform.sdk.spring.worker.JobWorkerRegistry;
import com.workflowplatform.sdk.transport.HttpInterceptor;
import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import com.workflowplatform.sdk.worker.config.JobSourceMode;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@AutoConfiguration
@EnableConfigurationProperties(WorkflowPlatformProperties.class)
@ConditionalOnProperty(prefix = "workflow-platform", name = "url")
public class WorkflowPlatformAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public WorkflowPlatformConfig workflowPlatformConfig(WorkflowPlatformProperties props) {
        // Step 1: Enforce mandatory API Key validation.
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "workflow-platform.api-key is required when workflow-platform.url is set.");
        }
        
        // Step 2: Build the core SDK RetryPolicy from properties.
        RetryPolicy retryPolicy = RetryPolicy.builder()
                .maxAttempts(props.getRetry().getMaxAttempts())
                .initialBackoff(props.getRetry().getInitialBackoff())
                .multiplier(props.getRetry().getMultiplier())
                .maxBackoff(props.getRetry().getMaxBackoff())
                .jitter(props.getRetry().getJitter())
                .build();
                
        // Step 3: Map properties and return final config bean.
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

    @Bean
    @ConditionalOnMissingBean
    public WorkflowPlatformClient workflowPlatformClient(
            WorkflowPlatformConfig config,
            List<HttpInterceptor> interceptors) {
        // Step 1: Instantiate the thread-safe core client.
        return new WorkflowPlatformClient(config, interceptors);
    }

    @Bean
    @ConditionalOnMissingBean
    public JobWorkerRegistry jobWorkerRegistry() {
        // Step 1: Register the in-memory metadata registry.
        return new JobWorkerRegistry();
    }

    @Bean
    @ConditionalOnMissingBean
    public static JobWorkerBeanPostProcessor jobWorkerBeanPostProcessor(
            JobWorkerRegistry registry) {
        // Step 1: Wire bean post processor to scan @JobWorker annotated methods.
        return new JobWorkerBeanPostProcessor(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public JobWorkerLifecycle jobWorkerLifecycle(JobWorkerRegistry registry,
            WorkflowPlatformClient client,
            WorkflowPlatformProperties properties) {
        // Step 1: Wire active lifecycle manager to handle worker start/stop.
        return new JobWorkerLifecycle(registry, client, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public MdcCorrelationInterceptor mdcCorrelationInterceptor() {
        // Step 1: Expose the MDC correlation log bridge.
        return MdcCorrelationInterceptor.create();
    }

    // -----------------------------------------------------------------
    // NESTED CONFIGURATIONS: Safely isolates optional class references
    // to prevent NoClassDefFoundError during class-loading.
    // -----------------------------------------------------------------

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "jakarta.validation.Validator")
    public static class JakartaValidationConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter jakartaValidatorAdapter(
                jakarta.validation.Validator validator) {
            // Step 1: Bind the optional Jakarta Validator adapter.
            return new com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter(validator);
        }

        @Bean
        @ConditionalOnMissingBean(POJOValidator.class)
        public POJOValidator pojoValidator(com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter adapter) {
            // Step 1: Expose POJOValidator implementation.
            return adapter::validate;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "io.opentelemetry.api.OpenTelemetry")
    public static class OpenTelemetryTracingConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration openTelemetryIntegration(
                io.opentelemetry.api.OpenTelemetry openTelemetry) {
            // Step 1: Bind the optional OpenTelemetry context propagation adapter.
            return new com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration(openTelemetry);
        }

        @Bean(name = "tracingHttpInterceptor")
        @ConditionalOnMissingBean(name = "tracingHttpInterceptor")
        public HttpInterceptor tracingHttpInterceptor(com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration otel) {
            // Step 1: Register the tracing interceptor to inject traceparent headers.
            return new com.workflowplatform.sdk.spring.tracing.TracingHttpInterceptor(otel);
        }
    }
}