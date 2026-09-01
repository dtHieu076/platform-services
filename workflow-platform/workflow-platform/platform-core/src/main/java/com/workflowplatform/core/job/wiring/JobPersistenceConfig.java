package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.infrastructure.persistence.adapter.JpaJobQueryAdapter;
import com.workflowplatform.core.job.infrastructure.persistence.mapper.JobJpaMapper;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobPersistenceConfig {
    @Bean
    JobJpaMapper jobJpaMapper() {
        return new JobJpaMapper();
    }

    @Bean
    JobQueryPort jobQueryPort(JobSpringDataRepository repository, JobJpaMapper mapper) {
        return new JpaJobQueryAdapter(repository, mapper);
    }
}
