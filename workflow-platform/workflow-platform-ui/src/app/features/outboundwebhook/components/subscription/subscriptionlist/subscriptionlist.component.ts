import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { OutboundWebhookSubscriptionStatus } from '../../../models/outboundwebhook.model';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import { selectSubscriptionListViewModel } from '../../../store/outboundwebhook.selectors';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
@Component({
  selector: 'app-outboundwebhook-subscriptionlist',
  standalone: true,
  imports: [FormsModule, RouterLink, EndpointStatusComponent],
  templateUrl: './subscriptionlist.component.html',
  styleUrl: './subscriptionlist.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SubscriptionListComponent implements OnInit {
  private readonly store = inject(Store);
  readonly vm = this.store.selectSignal(selectSubscriptionListViewModel);
  readonly endpointFilter = signal<string>('');
  readonly statusFilter = signal<OutboundWebhookSubscriptionStatus | null>(null);
  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.vm().total / this.vm().query.size)));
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
    this.load(0);
  }
  refresh(): void {
    this.load(this.vm().query.page);
  }
  onEndpointChange(id: string): void {
    this.endpointFilter.set(id);
    this.load(0);
  }
  onStatusChange(status: OutboundWebhookSubscriptionStatus | null): void {
    this.statusFilter.set(status);
    this.load(0);
  }
  resetFilters(): void {
    this.endpointFilter.set('');
    this.statusFilter.set(null);
    this.load(0);
  }
  page(offset: number): void {
    const nextPage = this.vm().query.page + offset;
    if (nextPage < 0 || nextPage >= this.totalPages()) {
      return;
    }
    this.load(nextPage);
  }
  pause(subscriptionId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.pauseSubscription({
        subscriptionId,
      }),
    );
  }
  activate(subscriptionId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.activateSubscription({
        subscriptionId,
      }),
    );
  }
  delete(subscriptionId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.deleteSubscription({
        subscriptionId,
      }),
    );
  }
  endpointName(endpointId: string): string {
    return this.vm().endpoints.find((endpoint) => endpoint.id === endpointId)?.name ?? 'Không xác định';
  }
  private load(page: number): void {
    this.store.dispatch(
      OutboundWebhookActions.loadSubscriptions({
        query: {
          ...this.vm().query,
          page,
          endpointId: this.endpointFilter() || null,
          status: this.statusFilter(),
        },
      }),
    );
  }
}
