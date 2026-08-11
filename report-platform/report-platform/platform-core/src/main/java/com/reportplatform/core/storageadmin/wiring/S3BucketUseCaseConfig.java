package com.reportplatform.core.storageadmin.wiring;

import com.reportplatform.core.storageadmin.application.port.in.CreateS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.in.DeleteS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.in.ListS3BucketsUseCase;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.application.usecase.CreateS3BucketUseCaseImpl;
import com.reportplatform.core.storageadmin.application.usecase.DeleteS3BucketUseCaseImpl;
import com.reportplatform.core.storageadmin.application.usecase.ListS3BucketsUseCaseImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class S3BucketUseCaseConfig {

    @Bean
    ListS3BucketsUseCase listS3BucketsUseCase(S3BucketGateway gateway) {
        return new ListS3BucketsUseCaseImpl(gateway);
    }

    @Bean
    CreateS3BucketUseCase createS3BucketUseCase(S3BucketGateway gateway) {
        return new CreateS3BucketUseCaseImpl(gateway);
    }

    @Bean
    DeleteS3BucketUseCase deleteS3BucketUseCase(S3BucketGateway gateway) {
        return new DeleteS3BucketUseCaseImpl(gateway);
    }
}
