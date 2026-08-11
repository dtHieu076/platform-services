package com.reportplatform.core.storageadmin.interfaces.rest;

import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.SecurityRole;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.storageadmin.application.port.in.CreateS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.in.DeleteS3BucketUseCase;
import com.reportplatform.core.storageadmin.application.port.in.ListS3BucketsUseCase;
import com.reportplatform.core.storageadmin.application.view.S3BucketView;
import com.reportplatform.core.storageadmin.interfaces.rest.dto.request.CreateS3BucketRequest;
import com.reportplatform.core.storageadmin.interfaces.rest.dto.response.S3BucketResponse;
import com.reportplatform.core.storageadmin.interfaces.rest.mapper.S3BucketRestMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/admin/storage/s3-buckets")
class S3BucketAdminController {

    private final ListS3BucketsUseCase listUseCase;
    private final CreateS3BucketUseCase createUseCase;
    private final DeleteS3BucketUseCase deleteUseCase;

    S3BucketAdminController(
            ListS3BucketsUseCase listUseCase,
            CreateS3BucketUseCase createUseCase,
            DeleteS3BucketUseCase deleteUseCase
    ) {
        this.listUseCase = Objects.requireNonNull(listUseCase, "listUseCase");
        this.createUseCase = Objects.requireNonNull(createUseCase, "createUseCase");
        this.deleteUseCase = Objects.requireNonNull(deleteUseCase, "deleteUseCase");
    }

    @GetMapping
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<List<S3BucketResponse>>> list() {
        List<S3BucketResponse> items = listUseCase.execute().stream()
                .map(S3BucketRestMapper::toResponse)
                .toList();

        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    @PostMapping
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<S3BucketResponse>> create(
            @Valid @RequestBody CreateS3BucketRequest request
    ) {
        S3BucketView view = createUseCase.execute(S3BucketRestMapper.toCommand(request));

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(S3BucketRestMapper.toResponse(view)));
    }

    @DeleteMapping("/{bucketName}")
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<Void>> delete(@PathVariable String bucketName) {
        deleteUseCase.execute(S3BucketRestMapper.toDeleteCommand(bucketName));

        return ResponseEntity.ok(ApiResponse.ok());
    }
}
