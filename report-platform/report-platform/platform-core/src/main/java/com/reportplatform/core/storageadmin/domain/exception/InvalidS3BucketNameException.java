package com.reportplatform.core.storageadmin.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class InvalidS3BucketNameException extends RuntimeException implements ValidationException {

    private static final String CODE = "STORAGE_S3_BUCKET_NAME_INVALID";

    public InvalidS3BucketNameException(String value) {
        super("Invalid S3 bucket name: " + value);
    }

    @Override
    public String errorCode() {
        return CODE;
    }
}
