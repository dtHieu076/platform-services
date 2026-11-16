import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { OutboundWebhookEndpointStatus } from '../../../models/outboundwebhook.model';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import { selectEndpointListViewModel } from '../../../store/outboundwebhook.selectors';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
@Component({
  selector: 'app-outboundwebhook-endpointlist',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, EndpointStatusComponent],
  templateUrl: './endpointlist.component.html',
  styleUrl: './endpointlist.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointListComponent implements OnInit {
  private readonly store = inject(Store);
  readonly vm = this.store.selectSignal(selectEndpointListViewModel);
  readonly search = signal('');
  readonly status = signal<OutboundWebhookEndpointStatus | null>(null);
  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.vm().total / this.vm().query.size)));
  ngOnInit(): void {
    this.load(0);
  }
  applyFilters(): void {
    this.load(0);
  }
  resetFilters(): void {
    this.search.set('');
    this.status.set(null);
    this.load(0);
  }
  page(offset: number): void {
    const nextPage = this.vm().query.page + offset;
    if (nextPage < 0 || nextPage >= this.totalPages()) {
      return;
    }
    this.load(nextPage);
  }
  pause(endpointId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.pauseEndpoint({
        endpointId,
      }),
    );
  }
  activate(endpointId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.activateEndpoint({
        endpointId,
      }),
    );
  }
  delete(endpointId: string): void {
    this.store.dispatch(
      OutboundWebhookActions.deleteEndpoint({
        endpointId,
      }),
    );
  }
  apply(): void {
    this.applyFilters();
  }
  reset(): void {
    this.resetFilters();
  }
  private load(page: number): void {
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoints({
        query: {
          page,
          size: 20,
          search: this.search().trim() || null,
          status: this.status(),
        },
      }),
    );
  }
}
