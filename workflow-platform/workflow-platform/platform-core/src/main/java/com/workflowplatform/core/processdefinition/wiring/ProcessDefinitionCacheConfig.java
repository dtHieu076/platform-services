package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionCachePort; import com.workflowplatform.core.processdefinition.infrastructure.cache.ProcessDefinitionCacheAdapter; import org.springframework.context.annotation.*;

@Configuration public class ProcessDefinitionCacheConfig { @Bean ProcessDefinitionCachePort processDefinitionCachePort(){return new ProcessDefinitionCacheAdapter();} }
