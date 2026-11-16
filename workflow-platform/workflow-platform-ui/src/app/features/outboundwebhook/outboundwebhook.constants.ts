import {
  OutboundWebhookDeliveryPolicy,
  OutboundWebhookDurationOption,
  OutboundWebhookEndpointQuery,
  OutboundWebhookEndpointStatus,
  OutboundWebhookFilter,
  OutboundWebhookFilterLogic,
  OutboundWebhookFilterOperator,
  OutboundWebhookNumberOption,
  OutboundWebhookSubscriptionQuery,
  OutboundWebhookSubscriptionStatus,
  OutboundWebhookTrigger,
} from './models/outboundwebhook.model';

export const OUTBOUND_WEBHOOK_FEATURE_KEY = 'outboundWebhook';
export const OUTBOUND_WEBHOOK_PAGE_SIZE_OPTIONS = [10, 20, 50, 100] as const;
export const OUTBOUND_WEBHOOK_MAX_PAGE_SIZE = 200;
export const DEFAULT_ENDPOINT_QUERY: OutboundWebhookEndpointQuery = { page: 0, size: 20, search: null, status: null };
export const DEFAULT_SUBSCRIPTION_QUERY: OutboundWebhookSubscriptionQuery = {
  page: 0,
  size: 20,
  endpointId: null,
  status: null,
};
export const DEFAULT_OUTBOUND_WEBHOOK_FILTER: OutboundWebhookFilter = { logic: 'AND', conditions: [] };
export const DEFAULT_OUTBOUND_WEBHOOK_TRIGGER: OutboundWebhookTrigger = {
  mode: 'IMMEDIATE',
  windowSeconds: null,
  threshold: null,
  cooldownSeconds: null,
  groupByFields: [],
};
export const DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY: OutboundWebhookDeliveryPolicy = {
  maxAttempts: 6,
  maxEventAgeSeconds: 86400,
  initialDelaySeconds: 30,
  maxDelaySeconds: 21600,
  backoffMultiplier: 2,
  retryableStatusCodes: [408, 425, 429, 500, 502, 503, 504],
};
export const OUTBOUND_WEBHOOK_ENDPOINT_STATUS_LABELS: Record<OutboundWebhookEndpointStatus, string> = {
  ACTIVE: 'Đang hoạt động',
  PAUSED: 'Đang tạm dừng',
  AUTO_PAUSED: 'Tự động tạm dừng',
  DELETED: 'Đã xóa',
};
export const OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_LABELS: Record<OutboundWebhookSubscriptionStatus, string> = {
  ACTIVE: 'Đang hoạt động',
  PAUSED: 'Đang tạm dừng',
  DELETED: 'Đã xóa',
};
export const OUTBOUND_WEBHOOK_ENDPOINT_STATUS_CLASSES: Record<OutboundWebhookEndpointStatus, string> = {
  ACTIVE: 'status-pill status-pill--active',
  PAUSED: 'status-pill status-pill--warning',
  AUTO_PAUSED: 'status-pill status-pill--danger',
  DELETED: 'status-pill status-pill--deleted',
};
export const OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_CLASSES: Record<OutboundWebhookSubscriptionStatus, string> = {
  ACTIVE: 'status-pill status-pill--active',
  PAUSED: 'status-pill status-pill--warning',
  DELETED: 'status-pill status-pill--deleted',
};
export const OUTBOUND_WEBHOOK_FILTER_LOGIC_LABELS: Record<OutboundWebhookFilterLogic, string> = {
  AND: 'Tất cả điều kiện đều đúng',
  OR: 'Chỉ cần một điều kiện đúng',
};
export const OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS: Record<OutboundWebhookFilterOperator, string> = {
  EQ: 'bằng',
  NEQ: 'khác',
  IN: 'là một trong',
  NOTIN: 'không thuộc',
  GT: 'lớn hơn',
  GTE: 'lớn hơn hoặc bằng',
  LT: 'nhỏ hơn',
  LTE: 'nhỏ hơn hoặc bằng',
  EXISTS: 'có giá trị',
  NOTEXISTS: 'không có giá trị',
  CONTAINS: 'chứa',
  STARTSWITH: 'bắt đầu bằng',
};
export const OUTBOUND_WEBHOOK_OPERATORS_WITHOUT_VALUE = new Set<OutboundWebhookFilterOperator>(['EXISTS', 'NOTEXISTS']);
export const OUTBOUND_WEBHOOK_COLLECTION_OPERATORS = new Set<OutboundWebhookFilterOperator>(['IN', 'NOTIN']);
export const OUTBOUND_WEBHOOK_TIMEOUT_OPTIONS: OutboundWebhookDurationOption[] = [
  { value: 5000, label: '5 giây' },
  { value: 10000, label: '10 giây' },
  { value: 15000, label: '15 giây' },
  { value: 30000, label: '30 giây' },
  { value: 60000, label: '60 giây' },
];
export const OUTBOUND_WEBHOOK_WINDOW_OPTIONS: OutboundWebhookDurationOption[] = [
  { value: 60, label: '1 phút' },
  { value: 300, label: '5 phút' },
  { value: 600, label: '10 phút' },
  { value: 900, label: '15 phút' },
  { value: 1800, label: '30 phút' },
  { value: 3600, label: '1 giờ' },
];
export const OUTBOUND_WEBHOOK_COOLDOWN_OPTIONS: OutboundWebhookDurationOption[] = [
  { value: 0, label: 'Không chờ' },
  { value: 300, label: '5 phút' },
  { value: 900, label: '15 phút' },
  { value: 1800, label: '30 phút' },
  { value: 3600, label: '1 giờ' },
  { value: 21600, label: '6 giờ' },
  { value: 86400, label: '24 giờ' },
];
export const OUTBOUND_WEBHOOK_SECRET_GRACE_OPTIONS: OutboundWebhookNumberOption[] = [
  { value: 15, label: '15 phút' },
  { value: 60, label: '1 giờ' },
  { value: 360, label: '6 giờ' },
  { value: 1440, label: '24 giờ' },
];
export const OUTBOUND_WEBHOOK_MAX_ATTEMPT_OPTIONS: OutboundWebhookNumberOption[] = [
  { value: 1, label: '1 lần' },
  { value: 3, label: '3 lần' },
  { value: 6, label: '6 lần' },
  { value: 10, label: '10 lần' },
  { value: 20, label: '20 lần' },
];
export const OUTBOUND_WEBHOOK_HTTP_RETRY_CODES = [408, 425, 429, 500, 502, 503, 504] as const;
export const OUTBOUND_WEBHOOK_ROUTE_SEGMENTS = {
  root: 'outboundwebhook',
  endpoints: 'endpoints',
  subscriptions: 'subscriptions',
  deliveries: 'deliveries',
  failures: 'failures',
  create: 'new',
  edit: 'edit',
} as const;
