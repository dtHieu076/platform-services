export interface ActiveJobItem {
  jobId?: string;
  zeebeJobKey?: number;
  topicName?: string;
  processInstanceId?: string;
  elementId?: string;
  elementName?: string;
  status?: string;
  lockedByServiceId?: string;
  lockedByServiceName?: string;
  workerInstanceId?: string;
  lockExpiryTime?: string;
  retryRemaining?: number;
  createdAt?: string;
}
