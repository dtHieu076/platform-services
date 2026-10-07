export type TimelineEventType =
  | 'INSTANCE_STARTED'
  | 'INSTANCE_SUSPENDED'
  | 'INSTANCE_RESUMED'
  | 'INSTANCE_TERMINATED'
  | 'INSTANCE_COMPLETED'
  | 'TOKEN_MOVED'
  | 'VARIABLE_OVERRIDDEN'
  | 'ELEMENT_ACTIVATED'
  | 'ELEMENT_COMPLETED'
  | 'ELEMENT_TERMINATED'
  | 'VARIABLE_UPDATED'
  | 'JOB_ACTIVATED'
  | 'JOB_COMPLETED'
  | 'JOB_FAILED'
  | 'JOB_CANCELED'
  | 'INCIDENT_OPENED'
  | 'INCIDENT_RESOLVED'
  | 'USER_TASK_CREATED'
  | 'USER_TASK_CLAIMED'
  | 'USER_TASK_COMPLETED'
  | 'USER_TASK_CANCELED';

export type TimelineEventSource = 'CORE' | 'ZEEBE_EXPORT' | 'SDK';

export interface TimelineEvent {
  id: string;
  occurredAt: string;
  eventType: TimelineEventType;
  source: TimelineEventSource;

  actorType?: string | null;
  actorId?: string | null;

  workerInstanceId?: string | null;
  workerServiceId?: string | null;
  workerServiceName?: string | null;

  elementId?: string | null;
  elementName?: string | null;
  elementInstanceKey?: number | null;

  jobKey?: number | null;
  topicName?: string | null;

  variablesReceived?: Record<string, unknown> | null;
  variablesEmitted?: Record<string, unknown> | null;

  errorCode?: string | null;
  errorMessage?: string | null;
  durationMs?: number | null;

  correlationId?: string | null;
  requestId?: string | null;
  metadata?: Record<string, unknown> | null;
}

export interface ProcessInstanceTimelineResponse {
  instanceId: string;
  items: TimelineEvent[];
  totalItems: number;
  page: number;
  pageSize: number;
}
