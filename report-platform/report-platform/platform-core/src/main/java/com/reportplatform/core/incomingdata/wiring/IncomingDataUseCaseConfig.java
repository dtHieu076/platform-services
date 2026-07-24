package com.reportplatform.core.incomingdata.wiring;

import com.reportplatform.core.incomingdata.application.port.in.*;
import com.reportplatform.core.incomingdata.application.port.out.*;
import com.reportplatform.core.incomingdata.application.usecase.*;
import com.reportplatform.core.incomingdata.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IncomingDataUseCaseConfig {

    @Bean
    ReceiveIncomingDataUseCase receiveIncomingDataUseCase(
            IncomingDataRepository r, IncomingDataEventPublisher p, IncomingDataTtlProvider t) {
        return new TransactionalReceiveIncomingDataUseCase(
                new ReceiveIncomingDataUseCaseImpl(r, p, t));
    }

    @Bean
    ClaimIncomingDataUseCase claimIncomingDataUseCase(
            IncomingDataRepository r, IncomingDataEventPublisher p) {
        return new TransactionalClaimIncomingDataUseCase(new ClaimIncomingDataUseCaseImpl(r, p));
    }

    @Bean
    MarkConsumedUseCase markConsumedUseCase(
            IncomingDataRepository r, IncomingDataEventPublisher p) {
        return new TransactionalMarkConsumedUseCase(new MarkConsumedUseCaseImpl(r, p));
    }

    @Bean
    PurgeExpiredIncomingDataUseCase purgeExpiredIncomingDataUseCase(
            IncomingDataRepository r, IncomingDataEventPublisher p) {
        return new TransactionalPurgeExpiredIncomingDataUseCase(
                new PurgeExpiredIncomingDataUseCaseImpl(r, p));
    }

    @Bean
    GetIncomingDataUseCase getIncomingDataUseCase(IncomingDataReadModel rm) {
        return new GetIncomingDataUseCaseImpl(rm);
    }
}
