package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.out.BpmnTargetElementParserPort; import com.workflowplatform.core.processinstance.infrastructure.bpmn.*; import org.springframework.context.annotation.*;

@Configuration public class ProcessInstanceBpmnConfig { @Bean BpmnTargetElementParserPort bpmnTargetElementParserPort(){return new BpmnTargetElementParserAdapter();} @Bean BpmnXmlStreamAdapter bpmnXmlStreamAdapter(){return new BpmnXmlStreamAdapter();} }
