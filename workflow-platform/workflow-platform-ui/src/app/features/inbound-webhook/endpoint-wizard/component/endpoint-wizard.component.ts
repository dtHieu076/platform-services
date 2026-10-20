import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, effect, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { Store } from '@ngrx/store';

import { EndpointWizardActions } from '../store/endpoint-wizard.action';
import { selectEndpointWizardState } from '../store/endpoint-wizard.reducer';
import { WizardStep } from '../types/endpoint-wizard.state';

import { StepProviderComponent } from './step-provider/step-provider.component';
import { StepBasicInfoComponent } from './step-basic-info/step-basic-info.component';
import { StepConfirmationComponent } from './step-confirmation/step-confirmation.component';
import { ToastService } from '../../../../share/ui/toast/toast.service';
interface StepMeta {
  readonly key: WizardStep;
  readonly label: string;
  readonly order: number;
}

@Component({
  selector: 'app-endpoint-wizard',
  standalone: true,
  imports: [CommonModule, StepProviderComponent, StepBasicInfoComponent, StepConfirmationComponent],
  templateUrl: './endpoint-wizard.component.html',
  styleUrl: './endpoint-wizard.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointWizardComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);

  private hasNavigatedAfterCreate = false;

  private readonly state = this.store.selectSignal(selectEndpointWizardState);

  protected readonly currentStep = computed(() => this.state()?.step ?? 'provider');
  protected readonly visitedSteps = computed(() => this.state()?.visitedSteps ?? []);
  protected readonly submitStatus = computed(() => this.state()?.submitStatus ?? 'idle');
  protected readonly createdEndpoint = computed(() => this.state()?.createdEndpoint);
  protected readonly draft = computed(() => this.state()?.draft);

  protected readonly steps: readonly StepMeta[] = [
    { key: 'provider', label: 'Chọn scheme', order: 1 },
    { key: 'config', label: 'Cấu hình', order: 2 },
    { key: 'confirmation', label: 'Xác nhận', order: 3 },
  ];

  constructor() {
    effect(() => {
      const created = this.createdEndpoint();
      if (!created || this.hasNavigatedAfterCreate) return;

      this.hasNavigatedAfterCreate = true;
      this.toast.success('Endpoint đã tạo thành công!');
      void this.router.navigate(['/inbound-webhooks', created.id]);
    });
  }

  ngOnInit(): void {
    // Wizard bắt đầu ở step 'provider' — nhưng nếu user vào lại qua
    // deep-link (không có draft), state đã reset ở ngOnDestroy lần trước.
    // Không cần dispatch gì ở đây.
  }

  ngOnDestroy(): void {
    this.store.dispatch(EndpointWizardActions.reset());
  }

  // ============================================================
  // Step helpers
  // ============================================================

  protected stepNumber(step: WizardStep): number {
    return this.steps.find((s) => s.key === step)?.order ?? 0;
  }

  protected isCurrent(step: WizardStep): boolean {
    return this.currentStep() === step;
  }

  protected isCompleted(step: WizardStep): boolean {
    const currentNum = this.stepNumber(this.currentStep());
    return this.stepNumber(step) < currentNum;
  }

  protected canNavigateTo(step: WizardStep): boolean {
    const order = this.stepNumber(step);
    const currentNum = this.stepNumber(this.currentStep());

    // Luôn cho phép back.
    if (order <= currentNum) return true;

    // Forward: chỉ cho phép nếu step đích đã visited.
    return this.visitedSteps().includes(step);
  }

  protected onStepClick(step: WizardStep): void {
    if (this.canNavigateTo(step)) {
      this.store.dispatch(EndpointWizardActions.goToStep({ step }));
    }
  }

  // ============================================================
  // Navigation
  // ============================================================

  protected onCancel(): void {
    void this.router.navigate(['/inbound-webhooks']);
  }
}
