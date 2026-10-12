package com.workflowplatform.core.usertask.service;

import com.workflowplatform.core.usertask.dto.request.SyncUserTaskRecordRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;

public interface UserTaskSyncService {

  UserTaskDetailResponse syncRecord(SyncUserTaskRecordRequest request);
}
