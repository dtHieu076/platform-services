import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { WebhookProvider } from '../../../models';
import { EndpointWizardActions } from '../../store/endpoint-wizard.action';
import { selectEndpointWizardState } from '../../store/endpoint-wizard.reducer';

interface ProviderOption {
  readonly key: WebhookProvider;
  readonly title: string;
  readonly subtitle: string;
  readonly signatureInfo: string;
  readonly icon: string;
}

@Component({
  selector: 'app-step-provider',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './step-provider.component.html',
  styleUrl: './step-provider.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StepProviderComponent {
  private readonly store = inject(Store);

  private readonly state = this.store.selectSignal(selectEndpointWizardState);

  protected readonly selected = computed<WebhookProvider | null>(() => this.state()?.draft.provider ?? null);

  protected readonly options: readonly ProviderOption[] = [
    {
      key: 'payos',
      title: 'PayOS',
      subtitle: 'Cổng thanh toán Việt Nam',
      signatureInfo: 'HMAC-SHA256 với header x-payos-signature (sort key + query string)',
      icon: 'payos',
    },
    {
      key: 'stripe',
      title: 'Stripe',
      subtitle: 'Payment gateway quốc tế',
      signatureInfo: 'HMAC-SHA256 với header Stripe-Signature (timestamp.payload)',
      icon: 'stripe',
    },
    {
      key: 'generic',
      title: 'Generic',
      subtitle: 'Provider tùy chỉnh',
      signatureInfo: 'HMAC-SHA256 với raw body + header tùy chỉnh',
      icon: 'generic',
    },
  ];

  protected onSelect(provider: WebhookProvider): void {
    this.store.dispatch(EndpointWizardActions.patchDraft({ patch: { provider } }));
  }

  protected onContinue(): void {
    if (!this.selected()) return;
    this.store.dispatch(EndpointWizardActions.nextStep());
  }

  protected onCancel(): void {
    this.store.dispatch(EndpointWizardActions.reset());
  }
}
