package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.*;
import org.springframework.context.annotation.*;

@Configuration
public class ProcessInstancePersistenceConfig {
    @Bean
    ProcessInstanceJpaMapper processInstanceJpaMapper() {
        return new ProcessInstanceJpaMapper();
    }

    @Bean
    ProcessInstanceElementJpaMapper processInstanceElementJpaMapper() {
        return new ProcessInstanceElementJpaMapper();
    }

    @Bean
    ProcessInstanceVariableJpaMapper processInstanceVariableJpaMapper() {
        return new ProcessInstanceVariableJpaMapper();
    }

    @Bean
    InstanceTokenMoveJpaMapper instanceTokenMoveJpaMapper() {
        return new InstanceTokenMoveJpaMapper();
    }

    @Bean
    ProcessInstanceRepositoryPort processInstanceRepositoryPort(ProcessInstanceSpringDataRepository r,
            ProcessInstanceJpaMapper m) {
        return new JpaProcessInstanceRepositoryAdapter(r, m);
    }

    @Bean
    ProcessInstanceElementRepositoryPort processInstanceElementRepositoryPort() {
        return new JpaProcessInstanceElementRepositoryAdapter();
    }

    @Bean
    ProcessInstanceVariableRepositoryPort processInstanceVariableRepositoryPort() {
        return new JpaProcessInstanceVariableRepositoryAdapter();
    }

    @Bean
    InstanceTokenMoveRepositoryPort instanceTokenMoveRepositoryPort() {
        return new JpaInstanceTokenMoveRepositoryAdapter();
    }

    @Bean
    ProcessInstanceQueryPort processInstanceQueryPort(ProcessInstanceSpringDataRepository r, IncidentQueryPort i,
            JobQueryPort j) {
        return new JpaProcessInstanceQueryAdapter(r, i, j);
    }

    @Bean
    ProcessInstanceHistoryQueryPort processInstanceHistoryQueryPort() {
        return new JpaProcessInstanceHistoryQueryAdapter();
    }
}
