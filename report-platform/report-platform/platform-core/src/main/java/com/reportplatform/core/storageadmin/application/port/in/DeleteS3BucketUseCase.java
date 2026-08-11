package com.reportplatform.core.storageadmin.application.port.in;

import com.reportplatform.core.storageadmin.application.command.DeleteS3BucketCommand;

public interface DeleteS3BucketUseCase {

    void execute(DeleteS3BucketCommand command);
}
