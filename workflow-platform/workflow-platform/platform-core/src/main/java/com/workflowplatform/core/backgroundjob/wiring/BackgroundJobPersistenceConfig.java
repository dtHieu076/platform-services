package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.backgroundjob.application.port.out.*; import com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter.*; import com.workflowplatform.core.backgroundjob.infrastructure.persistence.mapper.*; import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.*; import org.springframework.context.annotation.*; import java.time.Clock;

@Configuration public class BackgroundJobPersistenceConfig {
 @Bean BackgroundJobJpaMapper backgroundJobJpaMapper(){return new BackgroundJobJpaMapper();} @Bean BackgroundJobItemJpaMapper backgroundJobItemJpaMapper(){return new BackgroundJobItemJpaMapper();}
 @Bean BackgroundJobCreationRepository backgroundJobCreationRepository(BackgroundJobSpringDataRepository r){return new JpaBackgroundJobCreationRepositoryAdapter(r);} @Bean BackgroundJobRepositoryPort backgroundJobRepositoryPort(BackgroundJobSpringDataRepository r, Clock c){return new JpaBackgroundJobRepositoryAdapter(r,c);} @Bean BackgroundJobItemRepositoryPort backgroundJobItemRepositoryPort(BackgroundJobItemSpringDataRepository r, BackgroundJobItemJpaMapper m){return new JpaBackgroundJobItemRepositoryAdapter(r,m);} @Bean BackgroundJobQueryPort backgroundJobQueryPort(BackgroundJobSpringDataRepository r, BackgroundJobJpaMapper m){return new JpaBackgroundJobQueryAdapter(r,m);} @Bean BackgroundJobItemQueryPort backgroundJobItemQueryPort(BackgroundJobItemSpringDataRepository r){return new JpaBackgroundJobItemQueryAdapter(r);}
}
