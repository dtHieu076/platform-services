import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { OutboundWebhookDeliveryAttempt } from '../../../models/outboundwebhook.model';
import { formatHttpStatus, formatLatency, isSuccessfulHttpStatus } from '../../shared/outboundwebhook.util';
@Component({
  selector: 'app-outboundwebhook-deliverydetail',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './deliverydetail.component.html',
  styleUrl: './deliverydetail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeliveryDetailComponent {
  readonly attempt = input.required<OutboundWebhookDeliveryAttempt>();
  readonly close = output<void>();
  readonly formatHttpStatus = formatHttpStatus;
  readonly formatLatency = formatLatency;
  readonly success = isSuccessfulHttpStatus;
}
