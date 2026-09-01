package com.workflowplatform.core.incident.wiring;

import com.workflowplatform.core.incident.application.port.out.ZeebeIncidentCommandPort; import com.workflowplatform.core.incident.infrastructure.zeebe.ZeebeIncidentCommandAdapter; import org.springframework.context.annotation.*;

@Configuration public class IncidentZeebeConfig { @Bean ZeebeIncidentCommandPort zeebeIncidentCommandPort(){return new ZeebeIncidentCommandAdapter();} }
