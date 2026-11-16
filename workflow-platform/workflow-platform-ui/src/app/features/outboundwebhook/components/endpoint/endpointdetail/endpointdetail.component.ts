import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import {
  selectAttempts,
  selectDeadLetters,
  selectEndpointDetailViewModel,
  selectEndpointTestResult,
  selectRevealedSecret,
  selectRotatingSecret,
  selectTestingEndpoint,
} from '../../../store/outboundwebhook.selectors';
import { formatLatency, formatSuccessRate } from '../../shared/outboundwebhook.util';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
import { SecretDialogComponent } from '../../shared/secretdialog/secretdialog.component';
type EndpointDetailTab = 'overview' | 'subscriptions' | 'deliveries' | 'failures' | 'security';
@Component({
  selector: 'app-outboundwebhook-endpointdetail',
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink, EndpointStatusComponent, SecretDialogComponent],
  templateUrl: './endpointdetail.component.html',
  styleUrl: './endpointdetail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointDetailComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  readonly vm = this.store.selectSignal(selectEndpointDetailViewModel);
  readonly attempts = this.store.selectSignal(selectAttempts);
  readonly deadLetters = this.store.selectSignal(selectDeadLetters);
  readonly testResult = this.store.selectSignal(selectEndpointTestResult);
  readonly secret = this.store.selectSignal(selectRevealedSecret);
  readonly testing = this.store.selectSignal(selectTestingEndpoint);
  readonly rotating = this.store.selectSignal(selectRotatingSecret);
  readonly tab = signal<EndpointDetailTab>('overview');
  readonly successRate = computed(() => formatSuccessRate(this.vm().metrics?.successRate24h ?? 0));
  readonly latency = computed(() => formatLatency(this.vm().metrics?.p95LatencyMs ?? null));
  ngOnInit(): void {
    this.load();
  }
  setTab(value: EndpointDetailTab): void {
    this.tab.set(value);
  }
  pause(): void {
    const endpointId = this.endpointId();
    if (!endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.pauseEndpoint({
        endpointId,
      }),
    );
  }
  activate(): void {
    const endpointId = this.endpointId();
    if (!endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.activateEndpoint({
        endpointId,
      }),
    );
  }
  test(): void {
    const endpointId = this.endpointId();
    if (!endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.testEndpoint({
        endpointId,
        request: {
          samplePayload: {
            message: 'Kiểm tra kết nối từ Workflow Platform',
          },
        },
      }),
    );
  }
  rotate(): void {
    const endpointId = this.endpointId();
    if (!endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.rotateEndpointSecret({
        endpointId,
        request: {
          reason: 'Đổi khóa từ giao diện quản trị',
          gracePeriodMinutes: 60,
        },
      }),
    );
  }
  closeSecret(): void {
    this.store.dispatch(OutboundWebhookActions.clearRevealedSecret());
  }
  private load(): void {
    const endpointId = this.endpointId();
    if (!endpointId) {
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoint({
        endpointId,
      }),
    );
    this.store.dispatch(
      OutboundWebhookActions.loadMetrics({
        endpointId,
      }),
    );
    this.store.dispatch(
      OutboundWebhookActions.loadSubscriptions({
        query: {
          page: 0,
          size: 100,
          endpointId,
          status: null,
        },
      }),
    );
    this.store.dispatch(
      OutboundWebhookActions.loadAttempts({
        endpointId,
        query: {
          page: 0,
          size: 10,
          from: null,
          to: null,
        },
      }),
    );
    this.store.dispatch(
      OutboundWebhookActions.loadDeadLetters({
        endpointId,
        query: {
          page: 0,
          size: 10,
        },
      }),
    );
  }
  private endpointId(): string {
    return this.route.snapshot.paramMap.get('endpointId') ?? '';
  }
}
