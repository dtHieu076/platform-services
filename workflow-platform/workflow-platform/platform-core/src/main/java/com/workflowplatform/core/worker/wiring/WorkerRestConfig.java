package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.worker.interfaces.rest.mapper.WorkerRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerRestConfig {
    @Bean WorkerRestMapper workerRestMapper() { return new WorkerRestMapper(); }
}
