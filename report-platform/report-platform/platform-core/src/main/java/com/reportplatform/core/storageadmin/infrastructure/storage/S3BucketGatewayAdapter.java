package com.reportplatform.core.storageadmin.infrastructure.storage;

import com.reportplatform.core.platform.storage.StorageService;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.domain.model.S3BucketName;

import java.util.List;
import java.util.Objects;

public final class S3BucketGatewayAdapter implements S3BucketGateway {

    private final StorageService storageService;

    public S3BucketGatewayAdapter(StorageService storageService) {
        this.storageService = Objects.requireNonNull(storageService, "storageService");
    }

    @Override
    public List<S3BucketName> listBuckets() {
        return storageService.listBuckets().stream()
                .map(S3BucketName::of)
                .toList();
    }

    @Override
    public void createBucket(S3BucketName bucketName) {
        storageService.createBucket(bucketName.value());
    }

    @Override
    public void deleteBucket(S3BucketName bucketName) {
        storageService.deleteBucket(bucketName.value());
    }
}
