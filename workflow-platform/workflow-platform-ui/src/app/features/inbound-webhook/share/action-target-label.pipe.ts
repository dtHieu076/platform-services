import { Pipe, PipeTransform } from '@angular/core';

/**
 * Trả về target label phù hợp với action type.
 *
 * Thay cho việc lặp switch ở 3 nơi (list, detail, wizard). Provider
 * là dữ liệu, không phải theme — pipe chỉ render target key, không
 * mang ngữ nghĩa payment.
 */
@Pipe({ name: 'actionTargetLabel', standalone: true })
export class ActionTargetLabelPipe implements PipeTransform {
  transform(
    actionType: string | null | undefined,
    targetProcessKey: string | null | undefined,
    targetMessageName: string | null | undefined,
    targetSignalName: string | null | undefined,
  ): string {
    if (!actionType) return '—';
    switch (actionType) {
      case 'start_process':
        return targetProcessKey || '—';
      case 'correlate_message':
        return targetMessageName || '—';
      case 'broadcast_signal':
        return targetSignalName || '—';
      default:
        return '—';
    }
  }
}
