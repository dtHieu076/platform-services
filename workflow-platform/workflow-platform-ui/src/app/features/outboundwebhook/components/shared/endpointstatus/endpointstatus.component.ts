import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import {
  OutboundWebhookEndpointStatus,
  OutboundWebhookSubscriptionStatus,
  OutboundWebhookStatusView,
} from '../../../models/outboundwebhook.model';
import { getEndpointStatusView, getSubscriptionStatusView } from '../outboundwebhook.util';

@Component({
  selector: 'app-outboundwebhook-endpointstatus',
  standalone: true,
  templateUrl: './endpointstatus.component.html',
  styleUrl: './endpointstatus.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointStatusComponent {
  readonly status = input.required<OutboundWebhookEndpointStatus | OutboundWebhookSubscriptionStatus>();
  readonly type = input<'endpoint' | 'subscription'>('endpoint');
  readonly view = computed<OutboundWebhookStatusView>(() =>
    this.type() === 'endpoint'
      ? getEndpointStatusView(this.status() as OutboundWebhookEndpointStatus)
      : getSubscriptionStatusView(this.status() as OutboundWebhookSubscriptionStatus),
  );
}
