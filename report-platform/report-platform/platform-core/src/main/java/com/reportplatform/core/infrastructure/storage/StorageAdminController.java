package com.reportplatform.core.infrastructure.storage;

import com.reportplatform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/storage/buckets")
@RequiredArgsConstructor
public class StorageAdminController {

    private final StorageService storageService;

    @GetMapping
    @Operation(summary = "Danh sách tất cả S3 Buckets hiện có trên hệ thống lưu trữ")
    public ResponseEntity<ApiResponse<List<String>>> listBuckets() {
        return ResponseEntity.ok(ApiResponse.success(storageService.listBuckets()));
    }

    @PostMapping
    @Operation(summary = "Khởi tạo một S3 Bucket mới độc lập")
    public ResponseEntity<ApiResponse<String>> createBucket(@RequestParam String bucketName) {
        storageService.createBucket(bucketName.trim());
        return ResponseEntity.ok(ApiResponse.success("Bucket created successfully: " + bucketName));
    }

    @DeleteMapping("/{bucketName}")
    @Operation(summary = "Xóa bỏ một S3 Bucket")
    public ResponseEntity<ApiResponse<String>> deleteBucket(@PathVariable("bucketName") String bucketName) {
        return ResponseEntity.ok(ApiResponse.success("Bucket deleted successfully: " + bucketName));
    }
}