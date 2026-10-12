package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.HandlerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.RedisDedupAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.ValueTypeDispatcher;
import com.workflowplatform.core.shared.port.CachePort;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DispatcherConfig {

  @Bean
  DedupPort dedupPort(CachePort cache) {
    return new RedisDedupAdapter(cache);
  }

  @Bean
  HandlerRegistry handlerRegistry(List<ZeebeExportRecordHandler> handlers) {
    return new HandlerRegistry(handlers);
  }

  @Bean
  DispatcherPort dispatcherPort(HandlerRegistry registry) {
    return new ValueTypeDispatcher(registry);
  }
}
