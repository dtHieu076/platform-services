package com.reportplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JobStatusHistoryRepository extends JpaRepository<JobStatusHistoryEntity, UUID> {
}
