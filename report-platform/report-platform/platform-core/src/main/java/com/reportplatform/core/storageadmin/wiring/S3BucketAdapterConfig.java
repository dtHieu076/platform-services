package com.reportplatform.core.storageadmin.wiring;

import com.reportplatform.core.platform.storage.StorageService;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.infrastructure.storage.S3BucketGatewayAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class S3BucketAdapterConfig {

    @Bean
    S3BucketGateway s3BucketGateway(StorageService storageService) {
        return new S3BucketGatewayAdapter(storageService);
    }
}
