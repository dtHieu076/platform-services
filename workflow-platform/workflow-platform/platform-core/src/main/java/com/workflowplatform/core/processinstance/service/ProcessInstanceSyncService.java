package com.workflowplatform.core.processinstance.service;

import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceElementRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceVariableRecordRequest;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceVariableResponse;

public interface ProcessInstanceSyncService {

  /** Sync process instance lifecycle record from Zeebe exporter. */
  ProcessInstanceResponse syncInstance(SyncProcessInstanceRecordRequest request);

  /** Sync element lifecycle record from Zeebe exporter. */
  ProcessInstanceElementResponse syncElement(SyncProcessInstanceElementRecordRequest request);

  /** Sync variable record from Zeebe exporter. */
  ProcessInstanceVariableResponse syncVariable(SyncProcessInstanceVariableRecordRequest request);
}
