import { Pipe, PipeTransform } from '@angular/core';

import type { RemediationActionType } from '../models';

const KEY_MAP: Record<RemediationActionType, string> = {
  RETRY: 'selfhealing.actionType.retry',
  RESOLVE_WITH_VARIABLE: 'selfhealing.actionType.resolveWithVariable',
  CANCEL_INSTANCE: 'selfhealing.actionType.cancelInstance',
  MODIFY_TOKEN: 'selfhealing.actionType.modifyToken',
  COMPENSATION: 'selfhealing.actionType.compensation',
  CUSTOM_WEBHOOK: 'selfhealing.actionType.customWebhook',
  ESCALATE: 'selfhealing.actionType.escalate',
};

/**
 * Trả về i18n key cho action type.
 * Template dùng: `{{ value | actionTypeLabel | translate }}`.
 */
@Pipe({ name: 'actionTypeLabel', standalone: true })
export class ActionTypeLabelPipe implements PipeTransform {
  transform(value: RemediationActionType | null | undefined): string {
    if (!value) return '';
    return KEY_MAP[value] ?? '';
  }
}
