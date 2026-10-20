import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { EndpointWizardActions } from '../../store/endpoint-wizard.action';
import { selectEndpointWizardState } from '../../store/endpoint-wizard.reducer';
import { providerLabel } from '../../../share/provider-presets';

@Component({
  selector: 'app-step-confirmation',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './step-confirmation.component.html',
  styleUrl: './step-confirmation.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StepConfirmationComponent {
  private readonly store = inject(Store);

  private readonly state = this.store.selectSignal(selectEndpointWizardState);

  protected readonly draft = computed(() => this.state()?.draft);
  protected readonly submitStatus = computed(() => this.state()?.submitStatus ?? 'idle');
  protected readonly submitError = computed(() => this.state()?.submitError);

  protected getActionLabel(actionType: string | null): string {
    switch (actionType) {
      case 'start_process':
        return 'Start Process';
      case 'correlate_message':
        return 'Correlate Message';
      case 'broadcast_signal':
        return 'Broadcast Signal';
      default:
        return '—';
    }
  }

  protected getProviderLabel(provider: string | null): string {
    return providerLabel(provider);
  }

  protected getTargetLabel(): string {
    const d = this.draft();
    if (!d) return '—';
    if (d.actionType === 'start_process') return d.targetProcessKey;
    if (d.actionType === 'correlate_message') return d.targetMessageName;
    if (d.actionType === 'broadcast_signal') return d.targetSignalName;
    return '—';
  }

  protected mappingCount(): number {
    const d = this.draft();
    if (!d) return 0;
    return d.payloadMapping.filter((r) => r.variable.trim() && r.path.trim()).length;
  }

  protected onBack(): void {
    this.store.dispatch(EndpointWizardActions.previousStep());
  }

  protected onSubmit(): void {
    this.store.dispatch(EndpointWizardActions.submit());
  }

  protected maskChecksumKey(key: string | null | undefined): string {
    if (!key) return '—';
    const trimmed = key.trim();
    if (trimmed.length <= 8) return '••••••••';
    return trimmed.substring(0, 8) + '••••••••';
  }
}
