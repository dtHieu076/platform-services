export type OutboundWebhookEndpointStatus = 'ACTIVE' | 'PAUSED' | 'AUTO_PAUSED' | 'DELETED';
export type OutboundWebhookSubscriptionStatus = 'ACTIVE' | 'PAUSED' | 'DELETED';
export type OutboundWebhookEventStatus = 'PENDING' | 'PROCESSING' | 'DELIVERED' | 'DEAD_LETTER';
export type OutboundWebhookFailureClass =
  'TIMEOUT' | 'NETWORK' | 'HTTP_4XX' | 'HTTP_5XX' | 'SIGNATURE' | 'SERIALIZATION' | 'CONFIGURATION';
export type OutboundWebhookFilterLogic = 'AND' | 'OR';
export type OutboundWebhookFilterOperator =
  'EQ' | 'NEQ' | 'IN' | 'NOTIN' | 'GT' | 'GTE' | 'LT' | 'LTE' | 'EXISTS' | 'NOTEXISTS' | 'CONTAINS' | 'STARTSWITH';
export type OutboundWebhookTriggerMode = 'IMMEDIATE' | 'AGGREGATE';
export type OutboundWebhookFieldType = 'STRING' | 'NUMBER' | 'BOOLEAN' | 'DATETIME' | 'UUID' | 'ENUM';

export interface OutboundWebhookEndpoint {
  id: string;
  environmentId: string;
  name: string;
  description: string | null;
  targetUrl: string;
  ownerTeamId: string;
  rateLimitPerSecond: number;
  timeoutMs: number;
  secretPrefix: string;
  status: OutboundWebhookEndpointStatus;
  consecutiveFailures: number;
  lastSuccessAt: string | null;
  lastFailureAt: string | null;
  lastFailureReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateOutboundWebhookEndpointRequest {
  name: string;
  description: string | null;
  targetUrl: string;
  ownerTeamId: string;
  rateLimitPerSecond: number;
  timeoutMs: number;
}

export type UpdateOutboundWebhookEndpointRequest = CreateOutboundWebhookEndpointRequest;

export interface RotateOutboundWebhookSecretRequest {
  reason: string | null;
  gracePeriodMinutes: number;
}

export interface TestOutboundWebhookEndpointRequest {
  samplePayload: Record<string, unknown>;
}

export interface OutboundWebhookEndpointCreatedResponse {
  endpoint: OutboundWebhookEndpoint;
  fullSecret: string;
}

export interface OutboundWebhookEndpointTestResponse {
  httpStatus: number | null;
  latencyMs: number;
  reachable: boolean;
  responsePreview: string | null;
  error: string | null;
}

export interface OutboundWebhookFilter {
  logic: OutboundWebhookFilterLogic;
  conditions: OutboundWebhookFilterCondition[];
  groups?: OutboundWebhookFilterGroup[];
}

export interface OutboundWebhookFilterGroup {
  logic: OutboundWebhookFilterLogic;
  conditions: OutboundWebhookFilterCondition[];
}

export interface OutboundWebhookFilterCondition {
  field: string;
  operator: OutboundWebhookFilterOperator;
  value: unknown;
}

export interface OutboundWebhookTrigger {
  mode: OutboundWebhookTriggerMode;
  windowSeconds: number | null;
  threshold: number | null;
  cooldownSeconds: number | null;
  groupByFields: string[];
}

export interface OutboundWebhookDeliveryPolicy {
  maxAttempts: number;
  maxEventAgeSeconds: number;
  initialDelaySeconds: number;
  maxDelaySeconds: number;
  backoffMultiplier: number;
  retryableStatusCodes: number[];
}

export interface OutboundWebhookSubscription {
  id: string;
  environmentId: string;
  endpointId: string;
  name: string;
  description: string | null;
  eventTypes: string[];
  filter: OutboundWebhookFilter;
  trigger: OutboundWebhookTrigger;
  deliveryPolicy: OutboundWebhookDeliveryPolicy;
  ownerTeamId: string;
  status: OutboundWebhookSubscriptionStatus;
  priority: number;
  startAt: string | null;
  endAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateOutboundWebhookSubscriptionRequest {
  endpointId: string;
  name: string;
  description: string | null;
  eventTypes: string[];
  filter: OutboundWebhookFilter;
  trigger: OutboundWebhookTrigger;
  deliveryPolicy: OutboundWebhookDeliveryPolicy;
  ownerTeamId: string;
  priority: number;
  startAt: string | null;
  endAt: string | null;
}

export type UpdateOutboundWebhookSubscriptionRequest = Omit<CreateOutboundWebhookSubscriptionRequest, 'endpointId'>;

export interface TestOutboundWebhookSubscriptionRequest {
  eventType: string;
  payload: Record<string, unknown>;
  occurredAt: string | null;
}

export interface TestOutboundWebhookSubscriptionResponse {
  matched: boolean;
}

export interface OutboundWebhookDeliveryAttempt {
  id: string;
  eventId: string;
  subscriptionId: string;
  endpointId: string;
  attemptNumber: number;
  targetUrl: string;
  httpStatus: number | null;
  latencyMs: number;
  responseBodyPreview: string | null;
  errorMessage: string | null;
  failureClass: OutboundWebhookFailureClass | null;
  occurredAt: string;
}

export interface OutboundWebhookDeadLetter {
  id: string;
  sourceEventId: string;
  subscriptionId: string;
  endpointId: string;
  eventType: string;
  attemptCount: number;
  lastHttpStatus: number | null;
  lastFailureReason: string | null;
  occurredAt: string;
  updatedAt: string;
}

export interface ReplayOutboundWebhookEventRequest {
  reason: string;
}
export interface ReplayOutboundWebhookEventResponse {
  replayed: number;
}

export interface OutboundWebhookMetrics {
  delivered24h: number;
  attempts24h: number;
  deadLetters: number;
  successRate24h: number;
  p95LatencyMs: number | null;
  oldestPendingAt: string | null;
}

export interface OutboundWebhookEventType {
  code: string;
  name: string;
  description: string;
  category: string;
  schemaVersion: string;
  filterableFields: OutboundWebhookFilterableField[];
  samplePayload: Record<string, unknown>;
}

export interface OutboundWebhookFilterableField {
  path: string;
  name: string;
  description: string | null;
  type: OutboundWebhookFieldType;
  operators: OutboundWebhookFilterOperator[];
  options: OutboundWebhookFieldOption[];
}

export interface OutboundWebhookFieldOption {
  value: string | number | boolean;
  label: string;
}

export interface OutboundWebhookOverview {
  activeEndpoints: number;
  pausedEndpoints: number;
  autoPausedEndpoints: number;
  activeSubscriptions: number;
  delivered24h: number;
  attempts24h: number;
  deadLetters: number;
  successRate24h: number;
  p95LatencyMs: number | null;
  oldestPendingAt: string | null;
}

export interface OutboundWebhookPageResponse<T> {
  items: T[];
  totalItems: number;
  page: number;
  pageSize: number;
}
export interface OutboundWebhookEndpointQuery {
  page: number;
  size: number;
  search: string | null;
  status: OutboundWebhookEndpointStatus | null;
}
export interface OutboundWebhookSubscriptionQuery {
  page: number;
  size: number;
  endpointId: string | null;
  status: OutboundWebhookSubscriptionStatus | null;
}
export interface OutboundWebhookAttemptQuery {
  page: number;
  size: number;
  from: string | null;
  to: string | null;
}
export interface OutboundWebhookDeadLetterQuery {
  page: number;
  size: number;
}
export interface OutboundWebhookError {
  code: string | null;
  message: string;
  status: number | null;
  details: Record<string, unknown> | null;
}
export interface OutboundWebhookEndpointOption {
  id: string;
  name: string;
  targetUrl: string;
  status: OutboundWebhookEndpointStatus;
  disabled: boolean;
}
export interface OutboundWebhookStatusView {
  label: string;
  className: string;
}
export interface OutboundWebhookDurationOption {
  value: number;
  label: string;
}
export interface OutboundWebhookNumberOption {
  value: number;
  label: string;
}
export interface OutboundWebhookRuleSummary {
  eventDescription: string;
  conditionDescription: string;
  triggerDescription: string;
  retryDescription: string;
}
