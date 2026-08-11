package com.reportplatform.core.storageadmin.application.port.in;

import com.reportplatform.core.storageadmin.application.view.S3BucketView;

import java.util.List;

public interface ListS3BucketsUseCase {

    List<S3BucketView> execute();
}
