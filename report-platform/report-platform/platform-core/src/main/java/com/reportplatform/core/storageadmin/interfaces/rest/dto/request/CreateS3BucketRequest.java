package com.reportplatform.core.storageadmin.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateS3BucketRequest(

        @NotBlank
        @Size(min = 3, max = 63)
        @Pattern(
                regexp = "^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$",
                message = "bucketName must match AWS S3 bucket naming rules"
        )
        String bucketName
) {
}
