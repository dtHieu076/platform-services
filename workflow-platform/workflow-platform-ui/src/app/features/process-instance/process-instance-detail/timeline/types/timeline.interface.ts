import { TimelineEvent, TimelineEventType } from '../../../models';

export type TimelineFilterCategory = 'ALL' | 'INSTANCE' | 'ELEMENT' | 'JOB' | 'INCIDENT' | 'USER_TASK' | 'ADMIN';

export const EVENT_TYPE_TO_CATEGORY: Record<TimelineEventType, Exclude<TimelineFilterCategory, 'ALL'>> = {
  INSTANCE_STARTED: 'INSTANCE',
  INSTANCE_SUSPENDED: 'INSTANCE',
  INSTANCE_RESUMED: 'INSTANCE',
  INSTANCE_TERMINATED: 'INSTANCE',
  INSTANCE_COMPLETED: 'INSTANCE',
  TOKEN_MOVED: 'ADMIN',
  VARIABLE_OVERRIDDEN: 'ADMIN',
  ELEMENT_ACTIVATED: 'ELEMENT',
  ELEMENT_COMPLETED: 'ELEMENT',
  ELEMENT_TERMINATED: 'ELEMENT',
  VARIABLE_UPDATED: 'ELEMENT',
  JOB_ACTIVATED: 'JOB',
  JOB_COMPLETED: 'JOB',
  JOB_FAILED: 'JOB',
  JOB_CANCELED: 'JOB',
  INCIDENT_OPENED: 'INCIDENT',
  INCIDENT_RESOLVED: 'INCIDENT',
  USER_TASK_CREATED: 'USER_TASK',
  USER_TASK_CLAIMED: 'USER_TASK',
  USER_TASK_COMPLETED: 'USER_TASK',
  USER_TASK_CANCELED: 'USER_TASK',
};

export const EVENT_TYPE_ICON: Record<TimelineEventType, string> = {
  INSTANCE_STARTED: '🚀',
  INSTANCE_SUSPENDED: '⏸',
  INSTANCE_RESUMED: '▶️',
  INSTANCE_TERMINATED: '⛔',
  INSTANCE_COMPLETED: '✅',
  TOKEN_MOVED: '🔀',
  VARIABLE_OVERRIDDEN: '✏️',
  ELEMENT_ACTIVATED: '🔵',
  ELEMENT_COMPLETED: '✅',
  ELEMENT_TERMINATED: '⛔',
  VARIABLE_UPDATED: '📝',
  JOB_ACTIVATED: '⚙️',
  JOB_COMPLETED: '✅',
  JOB_FAILED: '❌',
  JOB_CANCELED: '🚫',
  INCIDENT_OPENED: '🔥',
  INCIDENT_RESOLVED: '🧯',
  USER_TASK_CREATED: '📋',
  USER_TASK_CLAIMED: '👤',
  USER_TASK_COMPLETED: '✅',
  USER_TASK_CANCELED: '🚫',
};

export function categoryOf(eventType: TimelineEventType): Exclude<TimelineFilterCategory, 'ALL'> {
  return EVENT_TYPE_TO_CATEGORY[eventType] ?? 'ELEMENT';
}

export function hasError(event: TimelineEvent): boolean {
  if (event.errorMessage) return true;
  if (event.eventType === 'JOB_FAILED') return true;
  if (event.eventType === 'INCIDENT_OPENED') return true;
  if (event.eventType === 'INSTANCE_TERMINATED') return true;
  return false;
}

export type { TimelineEvent };
