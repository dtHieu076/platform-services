package com.reportplatform.core.storageadmin.application.port.in;

import com.reportplatform.core.storageadmin.application.command.CreateS3BucketCommand;
import com.reportplatform.core.storageadmin.application.view.S3BucketView;

public interface CreateS3BucketUseCase {

    S3BucketView execute(CreateS3BucketCommand command);
}
