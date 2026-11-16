import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import {
  selectDeadLetters,
  selectEndpoints,
  selectLoadingDeadLetters,
  selectReplayingEventIds,
} from '../../../store/outboundwebhook.selectors';
@Component({
  selector: 'app-outboundwebhook-deadletterlist',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './deadletterlist.component.html',
  styleUrl: './deadletterlist.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeadLetterListComponent implements OnInit {
  private readonly store = inject(Store);
  readonly endpoints = this.store.selectSignal(selectEndpoints);
  readonly items = this.store.selectSignal(selectDeadLetters);
  readonly loading = this.store.selectSignal(selectLoadingDeadLetters);
  readonly replaying = this.store.selectSignal(selectReplayingEventIds);
  endpointId = '';
  reason = 'Hệ thống nhận đã sẵn sàng trở lại';
  ngOnInit(): void {
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoints({
        query: {
          page: 0,
          size: 100,
          search: null,
          status: null,
        },
      }),
    );
  }
  load(): void {
    if (!this.endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.loadDeadLetters({
        endpointId: this.endpointId,
        query: {
          page: 0,
          size: 50,
        },
      }),
    );
  }
  replay(eventId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.replayEvent({
        eventId,
        request: {
          reason: this.reason.trim() || 'Thử lại từ giao diện quản trị',
        },
      }),
    );
  }
  truncateId(id: string): string {
    if (!id) return '—';
    return id.length > 12 ? `${id.substring(0, 8)}...` : id;
  }
  copyId(id: string): void {
    if (id) {
      void navigator.clipboard.writeText(id);
    }
  }
}
