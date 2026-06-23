package com.reportplatform.core.job.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import java.util.UUID;

public interface JobStatusHistoryRepository extends JpaRepository<JobStatusHistoryEntity, UUID> {
}
