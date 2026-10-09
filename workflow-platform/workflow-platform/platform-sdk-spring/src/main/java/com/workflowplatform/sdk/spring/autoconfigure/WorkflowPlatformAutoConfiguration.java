package com.workflowplatform.sdk.spring.autoconfigure;

import com.workflowplatform.sdk.api.transport.POJOValidator;
import com.workflowplatform.sdk.client.WorkflowPlatformClient;
import com.workflowplatform.sdk.client.WorkflowPlatformConfig;
import com.workflowplatform.sdk.spring.logging.MdcCorrelationInterceptor;
import com.workflowplatform.sdk.spring.worker.JobWorkerBeanPostProcessor;
import com.workflowplatform.sdk.spring.worker.JobWorkerLifecycle;
import com.workflowplatform.sdk.spring.worker.JobWorkerRegistry;
import com.workflowplatform.sdk.transport.HttpInterceptor;
import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Auto-configuration chính của SDK khi chạy trong Spring Boot.
 *
 * <p>Chỉ kích hoạt khi có property {@code workflow-platform.url}. Đăng ký sẵn các bean cốt lõi:
 * config, client, registry, lifecycle, interceptor MDC. Các tích hợp tùy chọn (Jakarta Validation,
 * OpenTelemetry) được tách thành nested configuration và chỉ load khi class tương ứng có trên
 * classpath — tránh NoClassDefFoundError khi consumer không dùng.
 */
@AutoConfiguration
@EnableConfigurationProperties(WorkflowPlatformProperties.class)
@ConditionalOnProperty(prefix = "workflow-platform", name = "url")
public class WorkflowPlatformAutoConfiguration {

  /** Build config SDK immutable từ properties, đồng thời validate API key bắt buộc. */
  @Bean
  @ConditionalOnMissingBean
  public WorkflowPlatformConfig workflowPlatformConfig(WorkflowPlatformProperties props) {

    // API key là bắt buộc khi có url.
    if (props.getApiKey() == null || props.getApiKey().isBlank()) {
      throw new IllegalStateException(
          "workflow-platform.api-key is required when workflow-platform.url is set.");
    }

    // Dựng RetryPolicy cho HTTP REST từ properties.
    RetryPolicy retryPolicy =
        RetryPolicy.builder()
            .maxAttempts(props.getRetry().getMaxAttempts())
            .initialBackoff(props.getRetry().getInitialBackoff())
            .multiplier(props.getRetry().getMultiplier())
            .maxBackoff(props.getRetry().getMaxBackoff())
            .jitter(props.getRetry().getJitter())
            .build();

    // Map properties sang config SDK.
    WorkflowPlatformProperties.WebSocket ws = props.getWebsocket();
    return WorkflowPlatformConfig.builder()
        .url(props.getUrl())
        .apiVersion(props.getApiVersion())
        .apiKey(props.getApiKey())
        .environment(props.getEnvironment())
        .defaultTimeout(props.getDefaultTimeout())
        .retryPolicy(retryPolicy)
        .wsHeartbeatInterval(ws.getHeartbeatInterval())
        .wsReconnectInitialDelay(ws.getReconnectInitialDelay())
        .wsReconnectMaxDelay(ws.getReconnectMaxDelay())
        .wsPingTimeout(ws.getPingTimeout())
        .build();
  }

  /** Entry point chính mà developer dùng để tạo worker và gọi API. */
  @Bean
  @ConditionalOnMissingBean
  public WorkflowPlatformClient workflowPlatformClient(
      WorkflowPlatformConfig config, List<HttpInterceptor> interceptors) {
    return new WorkflowPlatformClient(config, interceptors);
  }

  /** Nơi lưu các worker đã đăng ký, dùng cho lifecycle quản lý. */
  @Bean
  @ConditionalOnMissingBean
  public JobWorkerRegistry jobWorkerRegistry() {
    return new JobWorkerRegistry();
  }

  /** BeanPostProcessor quét @JobWorker và tự động tạo worker sau khi bean khởi tạo xong. */
  @Bean
  @ConditionalOnMissingBean
  public static JobWorkerBeanPostProcessor jobWorkerBeanPostProcessor(JobWorkerRegistry registry) {
    return new JobWorkerBeanPostProcessor(registry);
  }

  /** Điều phối start/stop toàn bộ worker theo vòng đời Spring context. */
  @Bean
  @ConditionalOnMissingBean
  public JobWorkerLifecycle jobWorkerLifecycle(
      JobWorkerRegistry registry,
      WorkflowPlatformClient client,
      WorkflowPlatformProperties properties) {
    return new JobWorkerLifecycle(registry, client, properties);
  }

  /** Bridge correlation ID từ CorrelationContext sang MDC của SLF4J. */
  @Bean
  @ConditionalOnMissingBean
  public MdcCorrelationInterceptor mdcCorrelationInterceptor() {
    return MdcCorrelationInterceptor.create();
  }

  // --- Nested config: tách các class optional để tránh lỗi class-loading ---

  /**
   * Chỉ load khi có jakarta.validation.Validator trên classpath. Cung cấp POJOValidator để SDK chạy
   * validate cho parameter @Variables + @Valid.
   */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass(name = "jakarta.validation.Validator")
  public static class JakartaValidationConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter
        jakartaValidatorAdapter(jakarta.validation.Validator validator) {
      return new com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter(validator);
    }

    @Bean
    @ConditionalOnMissingBean(POJOValidator.class)
    public POJOValidator pojoValidator(
        com.workflowplatform.sdk.spring.validation.JakartaValidatorAdapter adapter) {
      return adapter::validate;
    }
  }

  /**
   * Chỉ load khi có OpenTelemetry trên classpath. Cung cấp integration và HTTP interceptor để
   * inject traceparent vào mọi request ra Platform.
   */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass(name = "io.opentelemetry.api.OpenTelemetry")
  public static class OpenTelemetryTracingConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration
        openTelemetryIntegration(io.opentelemetry.api.OpenTelemetry openTelemetry) {
      return new com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration(openTelemetry);
    }

    @Bean(name = "tracingHttpInterceptor")
    @ConditionalOnMissingBean(name = "tracingHttpInterceptor")
    public HttpInterceptor tracingHttpInterceptor(
        com.workflowplatform.sdk.spring.tracing.OpenTelemetryIntegration otel) {
      return new com.workflowplatform.sdk.spring.tracing.TracingHttpInterceptor(otel);
    }
  }
}
