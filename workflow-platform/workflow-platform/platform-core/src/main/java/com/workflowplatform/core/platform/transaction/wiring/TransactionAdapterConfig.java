package com.workflowplatform.core.platform.transaction.wiring;

import com.workflowplatform.core.platform.transaction.SpringUnitOfWorkAdapter;
import com.workflowplatform.core.shared.application.port.out.UnitOfWorkPort;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Default Spring transaction implementation for the shared unit-of-work contract. */
@Configuration
public class TransactionAdapterConfig {

    @Bean
    @ConditionalOnMissingBean(UnitOfWorkPort.class)
    UnitOfWorkPort unitOfWorkPort(PlatformTransactionManager transactionManager) {
        return new SpringUnitOfWorkAdapter(new TransactionTemplate(transactionManager));
    }
}
