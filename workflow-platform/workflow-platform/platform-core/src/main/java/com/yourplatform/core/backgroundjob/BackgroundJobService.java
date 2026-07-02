package com.yourplatform.core.backgroundjob;

import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;

import java.util.UUID;

/**
 * Service contract for generic background job queries.
 * Implementation reads from the "background_jobs" table shared by all
 * async workers (bulk retry, instance migrate, config restore, report export).
 */
public interface BackgroundJobService {

    // Get the current status and result of a background job by id
    BackgroundJobResponse getById(UUID id);
}
