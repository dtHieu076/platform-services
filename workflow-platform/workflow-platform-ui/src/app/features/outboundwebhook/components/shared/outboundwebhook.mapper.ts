import {
  CreateOutboundWebhookEndpointRequest,
  CreateOutboundWebhookSubscriptionRequest,
  OutboundWebhookDeliveryPolicy,
  OutboundWebhookEndpoint,
  OutboundWebhookEndpointOption,
  OutboundWebhookFilter,
  OutboundWebhookSubscription,
  OutboundWebhookTrigger,
  UpdateOutboundWebhookEndpointRequest,
  UpdateOutboundWebhookSubscriptionRequest,
} from '../../models/outboundwebhook.model';
import {
  DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY,
  DEFAULT_OUTBOUND_WEBHOOK_FILTER,
  DEFAULT_OUTBOUND_WEBHOOK_TRIGGER,
} from '../../outboundwebhook.constants';
export interface OutboundWebhookEndpointFormValue {
  name: string;
  description: string | null;
  targetUrl: string;
  ownerTeamId: string;
  rateLimitPerSecond: number;
  timeoutMs: number;
}
export interface OutboundWebhookSubscriptionFormValue {
  endpointId: string;
  name: string;
  description: string | null;
  eventTypes: string[];
  filter: OutboundWebhookFilter;
  trigger: OutboundWebhookTrigger;
  deliveryPolicy: OutboundWebhookDeliveryPolicy;
  ownerTeamId: string;
  priority: number;
  startAt: string | Date | null;
  endAt: string | Date | null;
}
export function mapEndpointFormToCreateRequest(
  value: OutboundWebhookEndpointFormValue,
): CreateOutboundWebhookEndpointRequest {
  return {
    name: required(value.name),
    description: optional(value.description),
    targetUrl: required(value.targetUrl),
    ownerTeamId: value.ownerTeamId,
    rateLimitPerSecond: value.rateLimitPerSecond,
    timeoutMs: value.timeoutMs,
  };
}
export function mapEndpointFormToUpdateRequest(
  value: OutboundWebhookEndpointFormValue,
): UpdateOutboundWebhookEndpointRequest {
  return mapEndpointFormToCreateRequest(value);
}
export function mapSubscriptionFormToCreateRequest(
  value: OutboundWebhookSubscriptionFormValue,
): CreateOutboundWebhookSubscriptionRequest {
  return {
    endpointId: value.endpointId,
    name: required(value.name),
    description: optional(value.description),
    eventTypes: unique(value.eventTypes),
    filter: normalizeFilter(value.filter),
    trigger: normalizeTrigger(value.trigger),
    deliveryPolicy: normalizePolicy(value.deliveryPolicy),
    ownerTeamId: value.ownerTeamId,
    priority: integer(value.priority, 0),
    startAt: iso(value.startAt),
    endAt: iso(value.endAt),
  };
}
export function mapSubscriptionFormToUpdateRequest(
  value: OutboundWebhookSubscriptionFormValue,
): UpdateOutboundWebhookSubscriptionRequest {
  const request = mapSubscriptionFormToCreateRequest(value);
  return {
    name: request.name,
    description: request.description,
    eventTypes: request.eventTypes,
    filter: request.filter,
    trigger: request.trigger,
    deliveryPolicy: request.deliveryPolicy,
    ownerTeamId: request.ownerTeamId,
    priority: request.priority,
    startAt: request.startAt,
    endAt: request.endAt,
  };
}
export function mapEndpointToFormValue(value: OutboundWebhookEndpoint): OutboundWebhookEndpointFormValue {
  return {
    name: value.name,
    description: value.description,
    targetUrl: value.targetUrl,
    ownerTeamId: value.ownerTeamId,
    rateLimitPerSecond: value.rateLimitPerSecond,
    timeoutMs: value.timeoutMs,
  };
}
export function mapSubscriptionToFormValue(value: OutboundWebhookSubscription): OutboundWebhookSubscriptionFormValue {
  return {
    endpointId: value.endpointId,
    name: value.name,
    description: value.description,
    eventTypes: [...value.eventTypes],
    filter: { logic: value.filter.logic, conditions: value.filter.conditions.map((condition) => ({ ...condition })) },
    trigger: { ...value.trigger, groupByFields: [...value.trigger.groupByFields] },
    deliveryPolicy: { ...value.deliveryPolicy, retryableStatusCodes: [...value.deliveryPolicy.retryableStatusCodes] },
    ownerTeamId: value.ownerTeamId,
    priority: value.priority,
    startAt: value.startAt,
    endAt: value.endAt,
  };
}
export function mapEndpointToOption(value: OutboundWebhookEndpoint): OutboundWebhookEndpointOption {
  return {
    id: value.id,
    name: value.name,
    targetUrl: value.targetUrl,
    status: value.status,
    disabled: value.status === 'DELETED',
  };
}
export function createDefaultEndpointFormValue(ownerTeamId = ''): OutboundWebhookEndpointFormValue {
  return { name: '', description: null, targetUrl: '', ownerTeamId, rateLimitPerSecond: 10, timeoutMs: 15000 };
}
export function createDefaultSubscriptionFormValue(
  endpointId = '',
  ownerTeamId = '',
): OutboundWebhookSubscriptionFormValue {
  return {
    endpointId,
    name: '',
    description: null,
    eventTypes: [],
    filter: { logic: DEFAULT_OUTBOUND_WEBHOOK_FILTER.logic, conditions: [] },
    trigger: { ...DEFAULT_OUTBOUND_WEBHOOK_TRIGGER, groupByFields: [] },
    deliveryPolicy: {
      ...DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY,
      retryableStatusCodes: [...DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY.retryableStatusCodes],
    },
    ownerTeamId,
    priority: 0,
    startAt: null,
    endAt: null,
  };
}
function normalizeFilter(value: OutboundWebhookFilter | null | undefined): OutboundWebhookFilter {
  if (!value) return { logic: 'AND', conditions: [], groups: [] };
  return {
    logic: value.logic ?? 'AND',
    conditions: (value.conditions ?? [])
      .filter((condition) => !!condition.field && !!condition.operator)
      .map((condition) => ({ field: condition.field.trim(), operator: condition.operator, value: condition.value })),
    groups: (value.groups ?? [])
      .map((g) => ({
        logic: g.logic ?? 'AND',
        conditions: (g.conditions ?? [])
          .filter((condition) => !!condition.field && !!condition.operator)
          .map((condition) => ({
            field: condition.field.trim(),
            operator: condition.operator,
            value: condition.value,
          })),
      }))
      .filter((g) => g.conditions.length > 0),
  };
}
function normalizeTrigger(value: OutboundWebhookTrigger | null | undefined): OutboundWebhookTrigger {
  if (!value || value.mode === 'IMMEDIATE')
    return { mode: 'IMMEDIATE', windowSeconds: null, threshold: null, cooldownSeconds: null, groupByFields: [] };
  return {
    mode: 'AGGREGATE',
    windowSeconds: value.windowSeconds ?? 300,
    threshold: value.threshold ?? 10,
    cooldownSeconds: value.cooldownSeconds ?? 0,
    groupByFields: unique(value.groupByFields),
  };
}
function normalizePolicy(value: OutboundWebhookDeliveryPolicy | null | undefined): OutboundWebhookDeliveryPolicy {
  const source = value ?? DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY;
  return {
    maxAttempts: integer(source.maxAttempts, 6),
    maxEventAgeSeconds: integer(source.maxEventAgeSeconds, 86400),
    initialDelaySeconds: integer(source.initialDelaySeconds, 30),
    maxDelaySeconds: integer(source.maxDelaySeconds, 21600),
    backoffMultiplier: source.backoffMultiplier >= 1 ? source.backoffMultiplier : 2,
    retryableStatusCodes: [
      ...new Set(
        source.retryableStatusCodes.filter((status) => Number.isInteger(status) && status >= 100 && status <= 599),
      ),
    ].sort((a, b) => a - b),
  };
}
function required(value: string): string {
  return value.trim();
}
function optional(value: string | null | undefined): string | null {
  return value?.trim() || null;
}
function unique(values: string[] | null | undefined): string[] {
  return [...new Set((values ?? []).map((value) => value.trim()).filter(Boolean))];
}
function integer(value: number, fallback: number): number {
  return Number.isFinite(value) ? Math.trunc(value) : fallback;
}
function iso(value: string | Date | null): string | null {
  if (!value) return null;
  const date = value instanceof Date ? value : new Date(value);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
}
