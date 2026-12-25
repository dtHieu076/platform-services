import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { FeatureFlagPanelComponent } from './feature-flag-panel.component';
import { LlmConfigPanelComponent, LlmProviderSaveRequest, LlmTestAdhocPayload } from './llm-config-panel.component';
import { PolicyConfigPanelComponent } from './policy-config-panel.component';
import { RedactionConfigPanelComponent } from './redaction-config-panel.component';
import { SelfhealingConfigActions } from '../store/selfhealing-config.action';
import { selectSelfhealingConfigState } from '../store/selfhealing-config.reducer';
import type { ConfigTab, SelfhealingConfigState } from '../types/selfhealing-config.state';
import type {
  CreateLlmProviderPayload,
  LlmProvider,
  LlmTestConnectionResult,
  PolicyConfig,
  RedactionConfig,
  SelfhealingFeatureFlag,
} from '../../models';
import { AutonomyProgressionPanelComponent } from './autonomy-progression-panel.component';

interface TabMeta {
  readonly key: ConfigTab;
  readonly labelKey: string;
}

@Component({
  selector: 'app-selfhealing-config',
  standalone: true,
  imports: [
    TranslatePipe,
    LlmConfigPanelComponent,
    PolicyConfigPanelComponent,
    RedactionConfigPanelComponent,
    FeatureFlagPanelComponent,
    AutonomyProgressionPanelComponent,
  ],
  templateUrl: './selfhealing-config.component.html',
  styleUrl: './selfhealing-config.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SelfhealingConfigComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ selfhealingConfig: SelfhealingConfigState }>);
  private readonly state = this.store.selectSignal(selectSelfhealingConfigState);

  protected readonly activeTab = computed(() => this.state()?.activeTab ?? 'llm');
  protected readonly config = computed(() => this.state()?.config ?? null);
  protected readonly configStatus = computed(() => this.state()?.configStatus ?? 'idle');
  protected readonly configError = computed(() => this.state()?.configError);

  protected readonly llmSaveStatus = computed(() => this.state()?.llmSaveStatus ?? 'idle');
  protected readonly llmSaveError = computed(() => this.state()?.llmSaveError);
  protected readonly llmTestStatus = computed(() => this.state()?.llmTestStatus ?? 'idle');
  protected readonly llmTestResult = computed(() => this.state()?.llmTestResult ?? null);
  protected readonly llmTestError = computed(() => this.state()?.llmTestError);

  protected readonly policySaveStatus = computed(() => this.state()?.policySaveStatus ?? 'idle');
  protected readonly policySaveError = computed(() => this.state()?.policySaveError);
  protected readonly autonomyProgression = computed(() => this.state()?.autonomyProgression ?? null);
  protected readonly autonomyProgressionStatus = computed(() => this.state()?.autonomyProgressionStatus ?? 'idle');
  protected readonly autonomyProgressionError = computed(() => this.state()?.autonomyProgressionError ?? null);
  protected readonly redactionSaveStatus = computed(() => this.state()?.redactionSaveStatus ?? 'idle');
  protected readonly redactionSaveError = computed(() => this.state()?.redactionSaveError);

  protected readonly featureFlagSaveStatus = computed(() => this.state()?.featureFlagSaveStatus ?? 'idle');
  protected readonly featureFlagSaveError = computed(() => this.state()?.featureFlagSaveError);

  protected readonly policyConfig = computed<PolicyConfig | null>(() => this.config()?.policy ?? null);
  protected readonly redactionConfig = computed<RedactionConfig | null>(() => this.config()?.redaction ?? null);
  protected readonly featureFlagConfig = computed<SelfhealingFeatureFlag | null>(
    () => this.config()?.featureFlag ?? null,
  );

  protected readonly providers = computed(() => this.state()?.config?.llmProviders ?? []);
  protected readonly selectedProviderId = computed(() => this.state()?.selectedProviderId ?? null);

  protected readonly tabs: readonly TabMeta[] = [
    { key: 'llm', labelKey: 'selfhealing.config.tabs.llm' },
    { key: 'policy', labelKey: 'selfhealing.config.tabs.policy' },
    { key: 'redaction', labelKey: 'selfhealing.config.tabs.redaction' },
    { key: 'featureFlag', labelKey: 'selfhealing.config.tabs.featureFlag' },
    { key: 'autonomy', labelKey: 'selfhealing.config.tabs.autonomy' },
  ];

  ngOnInit(): void {
    this.store.dispatch(SelfhealingConfigActions.loadConfig());
    this.store.dispatch(SelfhealingConfigActions.loadAutonomyProgression());
  }
  ngOnDestroy(): void {
    this.store.dispatch(SelfhealingConfigActions.reset());
  }

  protected setTab(tab: ConfigTab): void {
    this.store.dispatch(SelfhealingConfigActions.setActiveTab({ tab }));
    if (tab === 'autonomy' && !this.autonomyProgression()) {
      this.store.dispatch(SelfhealingConfigActions.loadAutonomyProgression());
    }
  }
  protected onTestLlm(adhoc?: LlmTestAdhocPayload): void {
    this.store.dispatch(SelfhealingConfigActions.testLlmConnection({ adhoc }));
  }

  protected onSelectProvider(id: string | null): void {
    this.store.dispatch(SelfhealingConfigActions.selectProvider({ id }));
  }

  protected onSaveProvider(event: LlmProviderSaveRequest): void {
    if (event.id) {
      this.store.dispatch(SelfhealingConfigActions.updateProvider({ id: event.id, payload: event.payload }));
    } else {
      this.store.dispatch(SelfhealingConfigActions.createProvider({ payload: event.payload }));
    }
  }

  protected onDeleteProvider(id: string): void {
    this.store.dispatch(SelfhealingConfigActions.deleteProvider({ id }));
  }

  protected onActivateProvider(id: string): void {
    this.store.dispatch(SelfhealingConfigActions.activateProvider({ id }));
  }
  protected onUpgradeAutonomy(): void {
    const p = this.autonomyProgression();
    if (!p?.next || !p.canUpgrade) return;
    this.store.dispatch(SelfhealingConfigActions.updateAutonomyLevel({ level: p.next.level }));
  }
  protected onDowngradeAutonomy(level: number): void {
    const currentLevel = this.autonomyProgression()?.current.level;

    if (
      currentLevel === undefined ||
      level < 0 ||
      level >= currentLevel ||
      this.autonomyProgressionStatus() === 'loading'
    ) {
      return;
    }

    this.store.dispatch(SelfhealingConfigActions.updateAutonomyLevel({ level }));
  }
  protected onSavePolicy(payload: PolicyConfig): void {
    this.store.dispatch(SelfhealingConfigActions.savePolicy({ payload }));
  }

  protected onSaveRedaction(payload: RedactionConfig): void {
    this.store.dispatch(SelfhealingConfigActions.saveRedaction({ payload }));
  }

  protected onSaveFeatureFlag(payload: SelfhealingFeatureFlag): void {
    this.store.dispatch(SelfhealingConfigActions.saveFeatureFlag({ payload }));
  }

  // Helper để truyền input cho panel (đảm bảo type-cast đúng)
  protected getTestResult(): LlmTestConnectionResult | null {
    return this.llmTestResult();
  }
}
