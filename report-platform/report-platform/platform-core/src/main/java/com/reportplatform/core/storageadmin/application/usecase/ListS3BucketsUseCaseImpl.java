package com.reportplatform.core.storageadmin.application.usecase;

import com.reportplatform.core.storageadmin.application.port.in.ListS3BucketsUseCase;
import com.reportplatform.core.storageadmin.application.port.out.S3BucketGateway;
import com.reportplatform.core.storageadmin.application.view.S3BucketView;
import com.reportplatform.core.storageadmin.domain.model.S3BucketName;

import java.util.List;
import java.util.Objects;

public final class ListS3BucketsUseCaseImpl implements ListS3BucketsUseCase {

    private final S3BucketGateway gateway;

    public ListS3BucketsUseCaseImpl(S3BucketGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    public List<S3BucketView> execute() {
        return gateway.listBuckets().stream()
                .map(S3BucketName::value)
                .map(S3BucketView::new)
                .toList();
    }
}
