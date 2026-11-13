package com.workflowplatform.core.backgroundjob.integration;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import java.util.Map;
import java.util.UUID;

/**
 * Extension point duy nhất cho module khác plug-in xử lý job.
 *
 * <p>Mỗi {@code @Component BackgroundJobExecutor} khai báo {@link #supportedType()} — runner tự
 * map type → executor. Type không có executor → runner complete job empty (preserve behavior của
 * các placeholder adapter trước đây).
 *
 * <p>Muốn thêm executor: tạo 1 class {@code @Component implements BackgroundJobExecutor} ở module
 * sở hữu (vd {@code processinstance}, {@code dashboard}) — không cần chạm vào module
 * {@code backgroundjob}.
 */
public interface BackgroundJobExecutor {

    BackgroundJobType supportedType();

    BackgroundJobWorkerResultResponse execute(UUID jobId, Map<String, Object> payload);
}