package com.reportplatform.core.storageadmin.application.port.out;

import com.reportplatform.core.storageadmin.domain.model.S3BucketName;

import java.util.List;

public interface S3BucketGateway {

    List<S3BucketName> listBuckets();

    void createBucket(S3BucketName bucketName);

    void deleteBucket(S3BucketName bucketName);
}
