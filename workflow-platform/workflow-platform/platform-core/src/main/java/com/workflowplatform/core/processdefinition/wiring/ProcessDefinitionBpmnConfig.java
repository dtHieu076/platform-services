package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.BpmnDiffPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnHashPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnParserPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnValidatorPort;
import com.workflowplatform.core.processdefinition.infrastructure.bpmn.Sha256BpmnHashAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.bpmn.XmlBpmnDiffAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.bpmn.XmlBpmnParserAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.bpmn.XmlBpmnValidatorAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình khởi tạo Bean cho các adapter phân tích, kiểm tra và băm BPMN.
 */
@Configuration
public class ProcessDefinitionBpmnConfig {

    @Bean
    public BpmnParserPort bpmnParserPort() {
        return new XmlBpmnParserAdapter();
    }

    @Bean
    public BpmnValidatorPort bpmnValidatorPort(BpmnParserPort parser) {
        return new XmlBpmnValidatorAdapter(parser);
    }

    @Bean
    public BpmnDiffPort bpmnDiffPort() {
        return new XmlBpmnDiffAdapter();
    }

    @Bean
    public BpmnHashPort bpmnHashPort() {
        return new Sha256BpmnHashAdapter();
    }
}