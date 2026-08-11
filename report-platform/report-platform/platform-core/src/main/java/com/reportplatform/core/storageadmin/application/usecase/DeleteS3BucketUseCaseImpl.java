package com.reportplatform.core.storageadmin.application.usecase;

import com.reportplatform.core.storageadmin.application.command.DeleteS3BucketCommand;
import com.reportplatform.core.storageadmin.application.port.in.DeleteS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.domain.model.S3BucketName;

import java.util.Objects;

public final class DeleteS3BucketUseCaseImpl implements DeleteS3BucketUseCase {

    private final S3BucketGateway gateway;

    public DeleteS3BucketUseCaseImpl(S3BucketGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    public void execute(DeleteS3BucketCommand command) {
        Objects.requireNonNull(command, "command");

        S3BucketName bucketName = S3BucketName.of(command.bucketName());
        gateway.deleteBucket(bucketName);
    }
}
