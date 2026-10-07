package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportDedupPolicy;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher.RedisZeebeExportDedupAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher.ZeebeExportRecordHandlerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher.ZeebeValueTypeDispatcher;
import com.workflowplatform.core.shared.application.port.out.CachePort;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportDispatcherConfig {
  @Bean
  ZeebeExportDedupPort zeebeExportDedupPort(CachePort cache, ZeebeExportDedupPolicy policy) {
    return new RedisZeebeExportDedupAdapter(cache, policy);
  }

  @Bean
  ZeebeExportRecordHandlerRegistry zeebeExportRecordHandlerRegistry(
      List<ZeebeExportRecordHandler> handlers) {
    return new ZeebeExportRecordHandlerRegistry(handlers);
  }

  @Bean
  ZeebeExportDispatcherPort zeebeExportDispatcherPort(ZeebeExportRecordHandlerRegistry registry) {
    return new ZeebeValueTypeDispatcher(registry);
  }
}
