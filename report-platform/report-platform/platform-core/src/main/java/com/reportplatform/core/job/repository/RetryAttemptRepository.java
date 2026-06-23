package com.reportplatform.core.job.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import java.util.UUID;

public interface RetryAttemptRepository extends JpaRepository<RetryAttemptEntity, UUID> {

    // CHANGED: thêm method resetCounter() — bắt buộc cho
    // DeadLetterService.retryDeadLetter().
    // Xoá toàn bộ RetryAttemptEntity cũ của job+attemptType trước khi admin chủ
    // động
    // retry từ DLQ. Nếu không xoá, RetryService.scheduleRetry() sẽ COUNT() ra số
    // lần
    // thử đã vượt MAX_ATTEMPTS ngay từ lần retry kế tiếp, đẩy job quay lại
    // DEAD_LETTER
    // ngay lập tức — vô hiệu hoá thao tác "Retry" của admin.
    @Modifying
    @Query("DELETE FROM RetryAttemptEntity ra WHERE ra.job.id = :jobId AND ra.attemptType = :type")
    void resetCounter(@Param("jobId") UUID jobId, @Param("type") RetryAttemptEntity.AttemptType type);
}