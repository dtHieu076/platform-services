package com.workflowplatform.core.worker;

import com.workflowplatform.core.worker.dto.WorkerResponse;

import java.util.List;
import java.util.UUID;

/**
 * Read-only service contract exposing the Platform's current worker
 * roster (Vòng 8 Lượt 1). Backed by the Redis worker registry — no DB
 * writes — so it can be called freely from AdminUI without impacting
 * the transactional load of the Job Gateway.
 */
public interface WorkerService {

    /**
     * Lists workers currently alive in the Redis registry, optionally
     * filtered by environment / service / topic. All filters are applied
     * client-side after the Redis SCAN; expected worker roster is small
     * (dozens to low hundreds) so the extra work is negligible.
     *
     * @param environment filter by environment name (e.g. "production");
     *                    null means "all environments"
     * @param serviceId   filter by backend service UUID; null means
     *                    "all services"
     * @param topic       filter by granted topic name; null means
     *                    "all topics"
     */
    List<WorkerResponse> list(String environment, UUID serviceId, String topic);
}