import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import {
  selectEndpoints,
  selectLoadingOverview,
  selectOutboundWebhookError,
  selectOverview,
} from '../../../store/outboundwebhook.selectors';
import { formatLatency, formatSuccessRate } from '../../shared/outboundwebhook.util';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
@Component({
  selector: 'app-outboundwebhook-overview',
  standalone: true,
  imports: [RouterLink, DatePipe, DecimalPipe, EndpointStatusComponent],
  templateUrl: './outboundwebhookoverview.component.html',
  styleUrl: './outboundwebhookoverview.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OutboundWebhookOverviewComponent implements OnInit {
  private readonly store = inject(Store);
  readonly overview = this.store.selectSignal(selectOverview);
  readonly endpoints = this.store.selectSignal(selectEndpoints);
  readonly loading = this.store.selectSignal(selectLoadingOverview);
  readonly error = this.store.selectSignal(selectOutboundWebhookError);
  readonly attentionEndpoints = computed(() =>
    this.endpoints()
      .filter((endpoint) => endpoint.status === 'AUTO_PAUSED' || endpoint.consecutiveFailures > 0)
      .slice(0, 5),
  );
  readonly successRate = computed(() => formatSuccessRate(this.overview()?.successRate24h ?? 0));
  readonly latency = computed(() => formatLatency(this.overview()?.p95LatencyMs ?? null));
  ngOnInit(): void {
    this.load();
  }
  refresh(): void {
    this.load();
  }
  private load(): void {
    this.store.dispatch(OutboundWebhookActions.loadOverview());
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoints({
        query: {
          page: 0,
          size: 20,
          search: null,
          status: null,
        },
      }),
    );
  }
}
