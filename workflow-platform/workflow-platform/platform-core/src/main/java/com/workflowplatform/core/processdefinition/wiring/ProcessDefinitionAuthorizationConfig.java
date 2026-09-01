package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.ScopeAuthorizationPort; import com.workflowplatform.core.processdefinition.infrastructure.authorization.ScopeAuthorizationAdapter; import org.springframework.context.annotation.*;

@Configuration public class ProcessDefinitionAuthorizationConfig { @Bean ScopeAuthorizationPort scopeAuthorizationPort(){return new ScopeAuthorizationAdapter();} }
