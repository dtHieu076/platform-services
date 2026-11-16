import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { OutboundWebhookDeliveryPolicy } from '../../../models/outboundwebhook.model';
import { OUTBOUND_WEBHOOK_HTTP_RETRY_CODES } from '../../../outboundwebhook.constants';
import { formatDuration } from '../../shared/outboundwebhook.util';

@Component({
  selector: 'app-outboundwebhook-deliverypolicyform',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './deliverypolicyform.component.html',
  styleUrl: './deliverypolicyform.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeliveryPolicyFormComponent {
  readonly value = input.required<OutboundWebhookDeliveryPolicy>();
  readonly valueChange = output<OutboundWebhookDeliveryPolicy>();
  readonly codes = OUTBOUND_WEBHOOK_HTTP_RETRY_CODES;
  readonly formatDuration = formatDuration;
  patch(p: Partial<OutboundWebhookDeliveryPolicy>) {
    this.valueChange.emit({ ...this.value(), ...p });
  }
  toggle(code: number) {
    const c = this.value().retryableStatusCodes;
    this.patch({ retryableStatusCodes: c.includes(code) ? c.filter((v) => v !== code) : [...c, code].sort() });
  }
}
