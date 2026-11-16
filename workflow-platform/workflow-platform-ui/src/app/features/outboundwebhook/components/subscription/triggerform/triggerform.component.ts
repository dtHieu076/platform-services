import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { OutboundWebhookFilterableField, OutboundWebhookTrigger } from '../../../models/outboundwebhook.model';
import { OUTBOUND_WEBHOOK_COOLDOWN_OPTIONS, OUTBOUND_WEBHOOK_WINDOW_OPTIONS } from '../../../outboundwebhook.constants';
@Component({
  selector: 'app-outboundwebhook-triggerform',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './triggerform.component.html',
  styleUrl: './triggerform.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TriggerFormComponent {
  readonly value = input.required<OutboundWebhookTrigger>();
  readonly fields = input<OutboundWebhookFilterableField[]>([]);
  readonly disabled = input(false);
  readonly valueChange = output<OutboundWebhookTrigger>();
  readonly windows = OUTBOUND_WEBHOOK_WINDOW_OPTIONS;
  readonly cooldowns = OUTBOUND_WEBHOOK_COOLDOWN_OPTIONS;
  mode(mode: 'IMMEDIATE' | 'AGGREGATE') {
    this.valueChange.emit(
      mode === 'IMMEDIATE'
        ? { mode, windowSeconds: null, threshold: null, cooldownSeconds: null, groupByFields: [] }
        : { mode, windowSeconds: 300, threshold: 10, cooldownSeconds: 900, groupByFields: [] },
    );
  }
  patch(patch: Partial<OutboundWebhookTrigger>) {
    this.valueChange.emit({ ...this.value(), ...patch });
  }
  toggleGroup(path: string) {
    const current = this.value().groupByFields;
    this.patch({ groupByFields: current.includes(path) ? current.filter((v) => v !== path) : [...current, path] });
  }
}
