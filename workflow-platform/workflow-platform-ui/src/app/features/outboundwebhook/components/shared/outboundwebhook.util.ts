import {
  OutboundWebhookDeliveryPolicy,
  OutboundWebhookEndpointStatus,
  OutboundWebhookEventType,
  OutboundWebhookFilter,
  OutboundWebhookFilterCondition,
  OutboundWebhookRuleSummary,
  OutboundWebhookStatusView,
  OutboundWebhookSubscriptionStatus,
  OutboundWebhookTrigger,
} from '../../models/outboundwebhook.model';
import {
  OUTBOUND_WEBHOOK_ENDPOINT_STATUS_CLASSES,
  OUTBOUND_WEBHOOK_ENDPOINT_STATUS_LABELS,
  OUTBOUND_WEBHOOK_FILTER_LOGIC_LABELS,
  OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS,
  OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_CLASSES,
  OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_LABELS,
} from '../../outboundwebhook.constants';

export function getEndpointStatusView(status: OutboundWebhookEndpointStatus): OutboundWebhookStatusView {
  return {
    label: OUTBOUND_WEBHOOK_ENDPOINT_STATUS_LABELS[status],
    className: OUTBOUND_WEBHOOK_ENDPOINT_STATUS_CLASSES[status],
  };
}
export function getSubscriptionStatusView(status: OutboundWebhookSubscriptionStatus): OutboundWebhookStatusView {
  return {
    label: OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_LABELS[status],
    className: OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_CLASSES[status],
  };
}
export function buildOutboundWebhookRuleSummary(
  eventTypes: string[],
  filter: OutboundWebhookFilter,
  trigger: OutboundWebhookTrigger,
  policy: OutboundWebhookDeliveryPolicy,
  catalog: OutboundWebhookEventType[],
): OutboundWebhookRuleSummary {
  return {
    eventDescription: describeEventTypes(eventTypes, catalog),
    conditionDescription: describeFilter(filter, catalog),
    triggerDescription: describeTrigger(trigger, catalog),
    retryDescription: describeDeliveryPolicy(policy),
  };
}
export function describeEventTypes(types: string[], catalog: OutboundWebhookEventType[]): string {
  if (!types.length) return 'Chưa chọn dữ liệu cần gửi';
  const names = types.map((type) => catalog.find((item) => item.code === type)?.name ?? type);
  if (names.length === 1) return names[0];
  if (names.length === 2) return `${names[0]} và ${names[1]}`;
  return `${names[0]}, ${names[1]} và ${names.length - 2} loại dữ liệu khác`;
}
export function describeFilter(filter: OutboundWebhookFilter, catalog: OutboundWebhookEventType[]): string {
  if (!filter.conditions.length) return 'Gửi tất cả dữ liệu đã chọn';
  const names = fieldNames(catalog);
  const values = filter.conditions.map((condition) => describeCondition(condition, names));
  return `${OUTBOUND_WEBHOOK_FILTER_LOGIC_LABELS[filter.logic]}: ${values.join(filter.logic === 'AND' ? ' và ' : ' hoặc ')}`;
}
export function describeTrigger(trigger: OutboundWebhookTrigger, catalog: OutboundWebhookEventType[]): string {
  if (trigger.mode === 'IMMEDIATE') return 'Gửi ngay khi có dữ liệu phù hợp';
  let value = `Gửi khi có ${trigger.threshold ?? 1} sự kiện trong ${formatDuration(trigger.windowSeconds ?? 60)}`;
  if (trigger.groupByFields.length) {
    const names = fieldNames(catalog);
    value += `, tính riêng theo ${trigger.groupByFields.map((field) => names.get(field) ?? field).join(', ')}`;
  }
  if ((trigger.cooldownSeconds ?? 0) > 0)
    value += `, chờ ${formatDuration(trigger.cooldownSeconds ?? 0)} trước khi gửi lại`;
  return value;
}
export function describeDeliveryPolicy(policy: OutboundWebhookDeliveryPolicy): string {
  return `Thử tối đa ${policy.maxAttempts} lần trong ${formatDuration(policy.maxEventAgeSeconds)}`;
}
export function formatDuration(totalSeconds: number): string {
  const seconds = Math.max(0, Math.trunc(totalSeconds));
  if (seconds === 0) return '0 giây';
  if (seconds % 86400 === 0) return `${seconds / 86400} ngày`;
  if (seconds % 3600 === 0) return `${seconds / 3600} giờ`;
  if (seconds % 60 === 0) return `${seconds / 60} phút`;
  return `${seconds} giây`;
}
export function formatSuccessRate(value: number): string {
  return new Intl.NumberFormat('vi-VN', {
    style: 'percent',
    minimumFractionDigits: 0,
    maximumFractionDigits: 1,
  }).format(Math.max(0, Math.min(1, value)));
}
export function formatLatency(value: number | null): string {
  if (value === null) return 'Chưa có dữ liệu';
  if (value < 1000) return `${Math.round(value)} ms`;
  return `${(value / 1000).toLocaleString('vi-VN', { minimumFractionDigits: 1, maximumFractionDigits: 2 })} giây`;
}
export function formatHttpStatus(value: number | null): string {
  return value === null ? 'Không có phản hồi' : `HTTP ${value}`;
}
export function isSuccessfulHttpStatus(value: number | null): boolean {
  return value !== null && value >= 200 && value < 300;
}
export function copyText(value: string): Promise<void> {
  return navigator.clipboard.writeText(value);
}
function describeCondition(condition: OutboundWebhookFilterCondition, names: Map<string, string>): string {
  const field = names.get(condition.field) ?? condition.field;
  const operator = OUTBOUND_WEBHOOK_FILTER_OPERATOR_LABELS[condition.operator];
  if (condition.operator === 'EXISTS' || condition.operator === 'NOTEXISTS') return `${field} ${operator}`;
  return `${field} ${operator} ${formatValue(condition.value)}`;
}
function formatValue(value: unknown): string {
  if (Array.isArray(value)) return value.map((item) => String(item)).join(', ');
  if (value === null || value === undefined) return 'trống';
  if (typeof value === 'boolean') return value ? 'Có' : 'Không';
  return String(value);
}
function fieldNames(catalog: OutboundWebhookEventType[]): Map<string, string> {
  const result = new Map<string, string>();
  for (const event of catalog)
    for (const field of event.filterableFields) if (!result.has(field.path)) result.set(field.path, field.name);
  return result;
}
