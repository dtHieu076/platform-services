import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { WebhookProvider } from '../../../models';
import { EndpointWizardActions } from '../../store/endpoint-wizard.action';
import { selectEndpointWizardState } from '../../store/endpoint-wizard.reducer';
import { PROVIDER_PRESETS, ProviderPreset } from '../../../share/provider-presets';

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

  protected readonly selected = computed<string | null>(() => this.state()?.draft.provider ?? null);

  /** Preset có adapter chuyên biệt (PayOS, Stripe). */
  protected readonly presetOptions: readonly ProviderPreset[] = PROVIDER_PRESETS.filter((p) => p.category === 'preset');

  /** Generic — dùng cho mọi nguồn khác. */
  protected readonly genericOptions: readonly ProviderPreset[] = PROVIDER_PRESETS.filter(
    (p) => p.category === 'generic',
  );

  protected onSelect(key: string): void {
    this.store.dispatch(EndpointWizardActions.patchDraft({ patch: { provider: key as WebhookProvider } }));
  }

  protected onContinue(): void {
    if (!this.selected()) return;
    this.store.dispatch(EndpointWizardActions.nextStep());
  }

  protected onCancel(): void {
    this.store.dispatch(EndpointWizardActions.reset());
  }
}
