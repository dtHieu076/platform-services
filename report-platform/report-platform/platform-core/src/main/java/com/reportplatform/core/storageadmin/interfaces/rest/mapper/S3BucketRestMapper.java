package com.reportplatform.core.storageadmin.interfaces.rest.mapper;

import com.reportplatform.core.storageadmin.application.command.CreateS3BucketCommand;
import com.reportplatform.core.storageadmin.application.command.DeleteS3BucketCommand;
import com.reportplatform.core.storageadmin.application.view.S3BucketView;
import com.reportplatform.core.storageadmin.interfaces.rest.dto.request.CreateS3BucketRequest;
import com.reportplatform.core.storageadmin.interfaces.rest.dto.response.S3BucketResponse;

public final class S3BucketRestMapper {

    private S3BucketRestMapper() {
    }

    public static CreateS3BucketCommand toCommand(CreateS3BucketRequest request) {
        return new CreateS3BucketCommand(request.bucketName());
    }

    public static DeleteS3BucketCommand toDeleteCommand(String bucketName) {
        return new DeleteS3BucketCommand(bucketName);
    }

    public static S3BucketResponse toResponse(S3BucketView view) {
        return new S3BucketResponse(view.name());
    }
}
