package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort; import com.workflowplatform.core.processdefinition.infrastructure.audit.ProcessDefinitionAuditAdapter; import org.springframework.context.annotation.*;

@Configuration public class ProcessDefinitionAuditConfig { @Bean ProcessDefinitionAuditPort processDefinitionAuditPort(){return new ProcessDefinitionAuditAdapter();} }
