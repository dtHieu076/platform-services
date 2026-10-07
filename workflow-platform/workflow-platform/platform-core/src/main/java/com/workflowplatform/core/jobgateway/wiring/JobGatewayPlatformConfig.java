package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.ProcessInstanceLookupPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerTimePort;
import com.workflowplatform.core.jobgateway.infrastructure.platform.NoopActiveJobRegistryAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.platform.RateLimitAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.platform.SystemWorkerTimeAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.platform.ZeebeJobCommandAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import io.camunda.zeebe.client.ZeebeClient;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayPlatformConfig {

  @Bean
  RateLimitPort jobGatewayRateLimitPort() {
    return new RateLimitAdapter();
  }

  @Bean
  WorkerTimePort jobGatewayWorkerTimePort(Clock jobGatewayClock) {
    return new SystemWorkerTimeAdapter(jobGatewayClock);
  }

  @Bean
  ActiveJobRegistryPort jobGatewayActiveJobRegistryPort() {
    return new NoopActiveJobRegistryAdapter();
  }

  @Bean
  JobCommandPort jobGatewayJobCommandPort(
      ZeebeClient zeebeClient,
      ZeebeExceptionTranslator zeebeExceptionTranslator,
      ProcessInstanceLookupPort processInstanceLookupPort,
      Clock jobGatewayClock) {
    return new ZeebeJobCommandAdapter(
        zeebeClient, zeebeExceptionTranslator, processInstanceLookupPort, jobGatewayClock);
  }
}
