package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.mapper.*;
import com.workflowplatform.core.processdefinition.domain.policy.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ProcessDefinitionUseCaseConfig {

    @Bean
    public Clock processDefinitionClock() {
        return Clock.systemUTC();
    }

    @Bean
    public ProcessDefinitionViewMapper processDefinitionViewMapper() {
        return new ProcessDefinitionViewMapper();
    }

    @Bean
    public ProcessDefinitionVersionViewMapper processDefinitionVersionViewMapper() {
        return new ProcessDefinitionVersionViewMapper();
    }

    @Bean
    public ReferencedTopicViewMapper referencedTopicViewMapper() {
        return new ReferencedTopicViewMapper();
    }

    @Bean
    public TagMasterViewMapper tagMasterViewMapper() {
        return new TagMasterViewMapper();
    }

    @Bean
    public BpmnValidationViewMapper bpmnValidationViewMapper() {
        return new BpmnValidationViewMapper();
    }

    @Bean
    public ProcessDeploymentPolicy processDeploymentPolicy() {
        return new ProcessDeploymentPolicy();
    }

    @Bean
    public ProcessDefinitionUniquenessPolicy processDefinitionUniquenessPolicy() {
        return new ProcessDefinitionUniquenessPolicy();
    }

    @Bean
    public ProcessSuspendPolicy processSuspendPolicy() {
        return new ProcessSuspendPolicy();
    }

    @Bean
    public ProcessActivatePolicy processActivatePolicy() {
        return new ProcessActivatePolicy();
    }

    @Bean
    public ProcessArchivePolicy processArchivePolicy() {
        return new ProcessArchivePolicy();
    }

    @Bean
    public ProcessUnarchivePolicy processUnarchivePolicy() {
        return new ProcessUnarchivePolicy();
    }

    @Bean
    public ProcessOwnerPolicy processOwnerPolicy() {
        return new ProcessOwnerPolicy();
    }

    @Bean
    public ProcessMetadataPolicy processMetadataPolicy() {
        return new ProcessMetadataPolicy();
    }

    @Bean
    public ProcessMigrationPolicy processMigrationPolicy() {
        return new ProcessMigrationPolicy();
    }

    @Bean
    public ProcessVersionPolicy processVersionPolicy() {
        return new ProcessVersionPolicy();
    }

    @Bean
    public BpmnValidationPolicy bpmnValidationPolicy() {
        return new BpmnValidationPolicy();
    }

    @Bean
    public BpmnDiffPolicy bpmnDiffPolicy() {
        return new BpmnDiffPolicy();
    }
}