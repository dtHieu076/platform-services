package com.reportplatform.core.infrastructure.storage;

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

    // Tự động kiểm tra và khởi tạo Bucket local lúc chạy ứng dụng (Rất hữu ích khi
    // chạy MinIO rỗng)
    @PostConstruct
    public void initBucket() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
            log.info("S3 Bucket '{}' already exists on MinIO.", bucketName);
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
            log.info("Successfully initialized S3 Bucket '{}' on MinIO local.", bucketName);
        } catch (Exception e) {
            log.error("Failed to verify/create S3 Bucket '{}' on MinIO", bucketName, e);
        }
    }

    public String upload(byte[] bytes, String path, String contentType) {
        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(path)
                    .contentType(contentType) // Chỉ định rõ Content-Type cho S3/MinIO
                    .contentDisposition("inline")
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromBytes(bytes));
            log.info("Successfully uploaded object to MinIO S3: {}", path);
            return path;
        } catch (Exception e) {
            log.error("Failed to upload object to MinIO S3 path: {}", path, e);
            throw new RuntimeException("MinIO S3 upload failed", e);
        }
    }

    public String upload(byte[] bytes, String path) {
        return upload(bytes, path, "application/octet-stream");
    }

    public String uploadTemp(byte[] bytes, String path, String contentType, int ttlMinutes) {
        return upload(bytes, path, contentType);
    }

    // Sinh Presigned URL thật có thời hạn hợp lệ kết nối thẳng tới MinIO của bạn
    // Sinh Presigned URL thật có thời hạn hợp lệ kết nối thẳng tới MinIO của bạn
    public String generatePresignedUrl(String storageKey, int expirationMinutes) {
        try {
            // KỸ THUẬT SENIOR: Tự động phân tích đuôi tệp tin để ép buộc MinIO trả về đúng
            // Content-Type trong Header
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
                            .bucket(bucketName)
                            .key(storageKey)
                            .responseContentType(finalContentType) // ÉP BUỘC CONTENT-TYPE TRẢ VỀ TRÊN TRÌNH DUYỆT
                            .responseContentDisposition("inline") // ÉP BUỘC HIỂN THỊ INLINE (XEM TRỰC TIẾP)
                    )
                    .build();

            PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
            String url = presignedRequest.url().toString();
            log.info("Successfully generated real MinIO presigned URL with forced headers: {}", url);
            return url;
        } catch (Exception e) {
            log.error("Failed to generate MinIO presigned URL for key: {}", storageKey, e);
            throw new RuntimeException("MinIO presigned URL generation failed", e);
        }
    }

    public void delete(String storageKey) {
        try {
            s3Client.deleteObject(builder -> builder.bucket(bucketName).key(storageKey));
            log.info("Successfully deleted MinIO object key: {}", storageKey);
        } catch (Exception e) {
            log.error("Failed to delete MinIO object key: {}", storageKey, e);
        }
    }

    // Thêm phương thức download tệp tin từ MinIO
    public byte[] download(String storageKey) {
        try {
            return s3Client.getObjectAsBytes(builder -> builder.bucket(bucketName).key(storageKey)).asByteArray();
        } catch (Exception e) {
            log.error("Failed to download object from MinIO S3 key: {}", storageKey, e);
            throw new RuntimeException("MinIO S3 download failed", e);
        }
    }
}