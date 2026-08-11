package com.reportplatform.core.storageadmin.application.usecase;

import com.reportplatform.core.storageadmin.application.command.CreateS3BucketCommand;
import com.reportplatform.core.storageadmin.application.port.in.CreateS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.application.view.S3BucketView;
import com.reportplatform.core.storageadmin.domain.model.S3BucketName;

import java.util.Objects;

public final class CreateS3BucketUseCaseImpl implements CreateS3BucketUseCase {

    private final S3BucketGateway gateway;

    public CreateS3BucketUseCaseImpl(S3BucketGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    public S3BucketView execute(CreateS3BucketCommand command) {
        Objects.requireNonNull(command, "command");

        S3BucketName bucketName = S3BucketName.of(command.bucketName());
        gateway.createBucket(bucketName);

        return new S3BucketView(bucketName.value());
    }
}
