import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { WebhookEventResponse, WebhookEventStatus } from '../../../models';
import { EndpointDetailActions } from '../../store/endpoint-detail.action';
import { EndpointDetailState } from '../../types/endpoint-detail.state';

const STATUS_OPTIONS: { value: WebhookEventStatus | ''; label: string }[] = [
  { value: '', label: 'Tất cả trạng thái' },
  { value: 'processed', label: 'Thành công' },
  { value: 'duplicated', label: 'Trùng lặp' },
  { value: 'rejected_signature', label: 'Sai signature' },
  { value: 'rejected_ip', label: 'IP bị chặn' },
  { value: 'rejected_rate_limit', label: 'Vượt rate limit' },
  { value: 'processing_failed', label: 'Xử lý thất bại' },
];

@Component({
  selector: 'app-event-log-tab',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './event-log-tab.component.html',
  styleUrl: './event-log-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EventLogTabComponent {
  private readonly store = inject(Store<{ endpointDetail: EndpointDetailState }>);

  readonly endpointId = input.required<string>();

  private readonly state = this.store.selectSignal((s) => s.endpointDetail);

  protected readonly events = computed<readonly WebhookEventResponse[]>(() => this.state()?.events.items ?? []);
  protected readonly status = computed(() => this.state()?.events.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.events.error ?? null);
  protected readonly pagination = computed(() => this.state()?.events.pagination ?? null);
  protected readonly filter = computed(() => this.state()?.events.filter ?? { page: 1, pageSize: 20 });

  protected readonly statusOptions = STATUS_OPTIONS;

  protected onStatusChange(value: string): void {
    this.store.dispatch(EndpointDetailActions.changeEventsStatus({ status: value || undefined }));
  }

  protected onPageChange(page: number): void {
    const p = this.pagination();
    if (!p) return;
    const total = p.totalPages ?? 1;
    if (page < 1 || page > total) return;
    this.store.dispatch(EndpointDetailActions.changeEventsPage({ page }));
  }

  protected onPageSizeChange(size: number): void {
    this.store.dispatch(EndpointDetailActions.changeEventsPageSize({ pageSize: size }));
  }

  protected onRowClick(event: WebhookEventResponse): void {
    this.store.dispatch(
      EndpointDetailActions.openEventDetail({
        endpointId: this.endpointId(),
        eventId: event.id,
      }),
    );
  }

  protected onRefresh(): void {
    this.store.dispatch(EndpointDetailActions.loadEvents({ id: this.endpointId() }));
  }

  protected getStatusLabel(status: WebhookEventStatus): string {
    switch (status) {
      case 'processed':
        return 'Thành công';
      case 'received':
        return 'Đang xử lý';
      case 'duplicated':
        return 'Trùng lặp';
      case 'rejected_signature':
        return 'Sai signature';
      case 'rejected_ip':
        return 'IP bị chặn';
      case 'rejected_rate_limit':
        return 'Vượt rate limit';
      case 'rejected_disabled':
        return 'Endpoint đã tắt';
      case 'processing_failed':
        return 'Xử lý thất bại';
      default:
        return status;
    }
  }

  protected getStatusClass(status: WebhookEventStatus): string {
    switch (status) {
      case 'processed':
        return 'status-pill--success';
      case 'received':
        return 'status-pill--info';
      case 'duplicated':
        return 'status-pill--muted';
      case 'rejected_signature':
      case 'rejected_ip':
      case 'rejected_rate_limit':
      case 'rejected_disabled':
      case 'processing_failed':
        return 'status-pill--danger';
      default:
        return 'status-pill--muted';
    }
  }

  protected truncateId(value: string | null): string {
    if (!value) return '—';
    return value.length > 12 ? `${value.slice(0, 8)}...` : value;
  }
}
