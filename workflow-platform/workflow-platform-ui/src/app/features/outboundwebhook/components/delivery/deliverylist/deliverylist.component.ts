import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { OutboundWebhookDeliveryAttempt } from '../../../models/outboundwebhook.model';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import { selectAttempts, selectEndpoints, selectLoadingAttempts } from '../../../store/outboundwebhook.selectors';
import { DeliveryDetailComponent } from '../deliverydetail/deliverydetail.component';
@Component({
  selector: 'app-outboundwebhook-deliverylist',
  standalone: true,
  imports: [DatePipe, FormsModule, DeliveryDetailComponent],
  templateUrl: './deliverylist.component.html',
  styleUrl: './deliverylist.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeliveryListComponent implements OnInit {
  private readonly store = inject(Store);
  readonly endpoints = this.store.selectSignal(selectEndpoints);
  readonly attempts = this.store.selectSignal(selectAttempts);
  readonly loading = this.store.selectSignal(selectLoadingAttempts);
  readonly selected = signal<OutboundWebhookDeliveryAttempt | null>(null);
  endpointId = '';
  from = '';
  to = '';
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
      OutboundWebhookActions.loadAttempts({
        endpointId: this.endpointId,
        query: {
          page: 0,
          size: 50,
          from: this.from ? new Date(this.from).toISOString() : null,
          to: this.to ? new Date(this.to).toISOString() : null,
        },
      }),
    );
  }
  resetFilters(): void {
    this.from = '';
    this.to = '';
    if (this.endpointId) {
      this.load();
    }
  }
}
