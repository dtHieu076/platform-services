// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/infrastructure/storage/StorageService.java

package com.reportplatform.core.infrastructure.storage;

import java.util.List;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${app.storage.bucket}")
    private String bucketName;

    // Local cache storing already verified buckets to optimize performance [1]
    private final java.util.Set<String> verifiedBuckets = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @PostConstruct
    public void initBucket() {
        ensureBucketExists(bucketName);
    }

    // Ensures the Bucket exists, automatically initializing on local MinIO if
    // missing [1]
    public void ensureBucketExists(String bucket) {
        String targetBucket = (bucket != null && !bucket.isBlank()) ? bucket : bucketName;
        if (verifiedBuckets.contains(targetBucket)) {
            return;
        }
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(targetBucket).build());
            verifiedBuckets.add(targetBucket);
            log.info("S3 Bucket '{}' verified and ready.", targetBucket);
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(targetBucket).build());
            verifiedBuckets.add(targetBucket);
            log.info("Successfully initialized S3 Bucket '{}' dynamically.", targetBucket);
        } catch (Exception e) {
            log.error("Failed to verify or initialize S3 Bucket '{}'", targetBucket, e);
        }
    }

    // --- DYNAMIC BUCKET UPLOAD METHODS --- [1]
    public String upload(String bucket, byte[] bytes, String path, String contentType) {
        String targetBucket = (bucket != null && !bucket.isBlank()) ? bucket : bucketName;
        ensureBucketExists(targetBucket);
        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(targetBucket)
                    .key(path)
                    .contentType(contentType)
                    .contentDisposition("inline")
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromBytes(bytes));
            log.info("Successfully uploaded object to S3 bucket [{}]: {}", targetBucket, path);
            return path;
        } catch (Exception e) {
            log.error("Failed to upload object to S3 bucket [{}], path: {}", targetBucket, path, e);
            throw new RuntimeException("S3 upload failed", e);
        }
    }

    public String upload(byte[] bytes, String path, String contentType) {
        return upload(bucketName, bytes, path, contentType);
    }

    public String upload(byte[] bytes, String path) {
        return upload(bucketName, bytes, path, "application/octet-stream");
    }

    public String uploadTemp(byte[] bytes, String path, String contentType, int ttlMinutes) {
        return upload(bucketName, bytes, path, contentType);
    }

    // --- DYNAMIC BUCKET PRESIGNED URL GENERATION METHODS --- [1]
    public String generatePresignedUrl(String bucket, String storageKey, int expirationMinutes) {
        String targetBucket = (bucket != null && !bucket.isBlank()) ? bucket : bucketName;
        ensureBucketExists(targetBucket);
        try {
            String contentType = "application/octet-stream";
            if (storageKey.toLowerCase().endsWith(".pdf")) {
                contentType = "application/pdf";
            } else if (storageKey.toLowerCase().endsWith(".html")) {
                contentType = "text/html";
            }

            final String finalContentType = contentType;

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(expirationMinutes))
                    .getObjectRequest(builder -> builder
                            .bucket(targetBucket)
                            .key(storageKey)
                            .responseContentType(finalContentType)
                            .responseContentDisposition("inline"))
                    .build();

            PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
            String url = presignedRequest.url().toString();
            log.info("Successfully generated S3 presigned URL for bucket '{}': {}", targetBucket, url);
            return url;
        } catch (Exception e) {
            log.error("Failed to generate S3 presigned URL for key '{}' in bucket '{}'", storageKey, targetBucket, e);
            throw new RuntimeException("S3 presigned URL generation failed", e);
        }
    }

    public String generatePresignedUrl(String storageKey, int expirationMinutes) {
        return generatePresignedUrl(bucketName, storageKey, expirationMinutes);
    }

    // --- DYNAMIC BUCKET DELETE METHODS --- [1]
    public void delete(String bucket, String storageKey) {
        String targetBucket = (bucket != null && !bucket.isBlank()) ? bucket : bucketName;
        try {
            s3Client.deleteObject(builder -> builder.bucket(targetBucket).key(storageKey));
            log.info("Successfully deleted object '{}' from S3 bucket '{}'", storageKey, targetBucket);
        } catch (Exception e) {
            log.error("Failed to delete object '{}' from S3 bucket '{}'", storageKey, targetBucket, e);
        }
    }

    public void delete(String storageKey) {
        delete(bucketName, storageKey);
    }

    // --- DYNAMIC BUCKET DOWNLOAD METHODS --- [1]
    public byte[] download(String bucket, String storageKey) {
        String targetBucket = (bucket != null && !bucket.isBlank()) ? bucket : bucketName;
        ensureBucketExists(targetBucket);
        try {
            return s3Client.getObjectAsBytes(builder -> builder.bucket(targetBucket).key(storageKey)).asByteArray();
        } catch (Exception e) {
            log.error("Failed to download object '{}' from S3 bucket '{}'", storageKey, targetBucket, e);
            throw new RuntimeException("S3 download failed", e);
        }
    }

    public byte[] download(String storageKey) {
        return download(bucketName, storageKey);
    }

    // --- INDEPENDENT S3 BUCKET MANAGEMENT METHODS ---
    public List<String> listBuckets() {
        try {
            return s3Client.listBuckets().buckets().stream()
                    .map(software.amazon.awssdk.services.s3.model.Bucket::name)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to list S3 buckets", e);
            return List.of();
        }
    }

    public void createBucket(String bucket) {
        try {
            s3Client.createBucket(builder -> builder.bucket(bucket));
            verifiedBuckets.add(bucket);
            log.info("Successfully created S3 Bucket '{}'", bucket);
        } catch (Exception e) {
            log.error("Failed to create S3 Bucket '{}'", bucket, e);
            throw new RuntimeException("Failed to create bucket: " + e.getMessage(), e);
        }
    }

    public void deleteBucket(String bucket) {
        try {
            s3Client.deleteBucket(builder -> builder.bucket(bucket));
            verifiedBuckets.remove(bucket);
            log.info("Successfully deleted S3 Bucket '{}'", bucket);
        } catch (Exception e) {
            log.error("Failed to delete S3 Bucket '{}'", bucket, e);
            throw new RuntimeException("Failed to delete bucket: " + e.getMessage(), e);
        }
    }
}