import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { OutboundWebhookEndpoint } from '../../../models/outboundwebhook.model';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
@Component({
  selector: 'app-outboundwebhook-endpointselector',
  standalone: true,
  imports: [FormsModule, EndpointStatusComponent],
  templateUrl: './endpointselector.component.html',
  styleUrl: './endpointselector.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointSelectorComponent {
  readonly endpoints = input<OutboundWebhookEndpoint[]>([]);
  readonly selectedId = input<string | null>(null);
  readonly disabled = input(false);
  readonly selectionChange = output<string>();
  readonly activeEndpoints = computed(() => this.endpoints().filter((e) => e.status !== 'DELETED'));
  select(id: string): void {
    if (!this.disabled()) this.selectionChange.emit(id);
  }
}
