package com.workflowplatform.core.backgroundjob;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.stream.Stream;

@Repository
public interface BackgroundJobItemRepository extends JpaRepository<BackgroundJobItemEntity, UUID> {

    /**
     * Truy vấn dạng Stream giúp xuất tệp tin CSV tuần tự bằng kỹ thuật phân cụm của
     * JDBC (Cursor Streaming),
     * tránh việc nạp hàng chục nghìn thực thể vào Hibernate Session cùng một lúc.
     */
    @Query("SELECT item FROM BackgroundJobItemEntity item WHERE item.backgroundJobId = :jobId ORDER BY item.processedAt ASC")
    Stream<BackgroundJobItemEntity> streamAllByBackgroundJobId(@Param("jobId") UUID jobId);
}