import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { PerformanceInsightCardComponent } from './insight-card.component';
import { PerformanceInsightActions } from '../store/performance-insight.action';
import { selectPerformanceInsightState } from '../store/performance-insight.reducer';
import type { PerformanceInsightState } from '../types/performance-insight.state';
import type {
  DiagnosisType,
  PerformanceAlertConfig,
  PerformanceFeedback,
  PerformanceInsightStatus,
  SystemHealth,
  WatchElement,
} from '../../models';
import { SelfhealingRealtimeStore } from '../../selfhealing-realtime.store';
import { SystemHealthBannerComponent } from './system-health-banner.component';
import { WatchlistPanelComponent } from './watchlist-panel.component';
import { NotificationConfigPanelComponent } from './notification-config-panel.component';
import { PerformanceHelpModalComponent } from './performance-help-modal.component';

interface StatusChip {
  readonly value: PerformanceInsightStatus | undefined;
  readonly labelKey: string;
}

@Component({
  selector: 'app-performance-insight-inbox',
  standalone: true,
  imports: [
    FormsModule,
    TranslatePipe,
    PerformanceInsightCardComponent,
    SystemHealthBannerComponent,
    WatchlistPanelComponent,
    NotificationConfigPanelComponent,
    PerformanceHelpModalComponent,
  ],
  templateUrl: './performance-insight-inbox.component.html',
  styleUrl: './performance-insight-inbox.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PerformanceInsightInboxComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ performanceInsight: PerformanceInsightState }>);
  private readonly realtimeStore = inject(SelfhealingRealtimeStore);
  private readonly state = this.store.selectSignal(selectPerformanceInsightState);

  protected readonly items = computed(() => this.state()?.items ?? []);
  protected readonly status = computed(() => this.state()?.listStatus ?? 'idle');
  protected readonly error = computed(() => this.state()?.listError);
  protected readonly pagination = computed(() => this.state()?.pagination);
  protected readonly filter = computed(() => this.state()?.filter);
  protected readonly summary = computed(() => this.state()?.summary);
  protected readonly feedbackSubmitting = computed(() => this.state()?.feedbackStatus === 'loading');

  protected readonly activeTab = computed(() => this.state()?.activeTab ?? 'insights');
  protected readonly health = computed(() => this.state()?.health ?? null);
  protected readonly watchlist = computed<readonly WatchElement[]>(() => this.state()?.watchlist ?? []);
  protected readonly alertConfig = computed<PerformanceAlertConfig | null>(() => this.state()?.alertConfig ?? null);
  protected readonly alertConfigSaving = computed(() => this.state()?.alertConfigStatus === 'loading');
  protected readonly showHelpModal = signal(false);
  private static readonly HELP_SEEN_KEY = 'sh_perf_help_seen';

  protected readonly searchInput = signal('');
  protected readonly timePreset = signal<'24h' | '7d' | '30d' | 'all'>('7d');
  protected readonly diagnosisFilter = signal<DiagnosisType | undefined>(undefined);

  private healthPollTimer?: ReturnType<typeof setInterval>;

  protected readonly statusOptions: readonly StatusChip[] = [
    { value: undefined, labelKey: 'selfhealing.performance.chip.all' },
    { value: 'NEW', labelKey: 'selfhealing.performance.status.new' },
    { value: 'ACKNOWLEDGED', labelKey: 'selfhealing.performance.status.acknowledged' },
    { value: 'ACTIONED', labelKey: 'selfhealing.performance.status.actioned' },
    { value: 'DISMISSED', labelKey: 'selfhealing.performance.status.dismissed' },
    { value: 'FALSE_ALARM', labelKey: 'selfhealing.performance.status.falseAlarm' },
  ];

  protected readonly diagnosisOptions: readonly { value: DiagnosisType | undefined; labelKey: string }[] = [
    { value: undefined, labelKey: 'selfhealing.performance.diagnosis.all' },
    { value: 'RESOURCE_CONTENTION', labelKey: 'selfhealing.performance.diagnosis.resourceContention' },
    { value: 'LOGIC_REGRESSION', labelKey: 'selfhealing.performance.diagnosis.logicRegression' },
    { value: 'CONFIG_MISMATCH', labelKey: 'selfhealing.performance.diagnosis.configMismatch' },
    { value: 'CAPACITY_SHORTAGE', labelKey: 'selfhealing.performance.diagnosis.capacityShortage' },
    { value: 'TRAFFIC_SHIFT', labelKey: 'selfhealing.performance.diagnosis.trafficShift' },
    { value: 'DEGRADING_TREND', labelKey: 'selfhealing.performance.diagnosis.degradingTrend' },
    { value: 'IDLE_WORKER', labelKey: 'selfhealing.performance.diagnosis.idleWorker' },
    { value: 'UNUSED_ELEMENT', labelKey: 'selfhealing.performance.diagnosis.unusedElement' },
  ];

  protected readonly timePresetOptions: readonly { value: '24h' | '7d' | '30d' | 'all'; labelKey: string }[] = [
    { value: '24h', labelKey: 'selfhealing.performance.timePreset.h24' },
    { value: '7d', labelKey: 'selfhealing.performance.timePreset.d7' },
    { value: '30d', labelKey: 'selfhealing.performance.timePreset.d30' },
    { value: 'all', labelKey: 'selfhealing.performance.timePreset.all' },
  ];

  ngOnInit(): void {
    this.store.dispatch(PerformanceInsightActions.loadList({}));
    this.store.dispatch(PerformanceInsightActions.loadHealth());
    this.store.dispatch(PerformanceInsightActions.loadWatchlist());
    this.store.dispatch(PerformanceInsightActions.loadAlertConfig());
    this.realtimeStore.startForPerformanceInsights();

    if (!localStorage.getItem(PerformanceInsightInboxComponent.HELP_SEEN_KEY)) {
      this.showHelpModal.set(true);
    }

    // Fallback polling: BE chưa publish WebSocket → refresh health + list
    // mỗi 60s để user thấy insight mới xuất hiện. Dừng khi tab ẩn.
    this.healthPollTimer = setInterval(() => {
      if (document.visibilityState === 'visible') {
        this.store.dispatch(PerformanceInsightActions.loadHealth());
        this.store.dispatch(PerformanceInsightActions.loadList({}));
      }
    }, 60_000);
  }

  ngOnDestroy(): void {
    if (this.healthPollTimer) clearInterval(this.healthPollTimer);
    this.realtimeStore.stop();
    this.store.dispatch(PerformanceInsightActions.reset());
  }

  protected setTab(tab: 'insights' | 'watchlist' | 'settings'): void {
    this.store.dispatch(PerformanceInsightActions.setTab({ tab }));
  }

  protected openHelp(): void {
    this.showHelpModal.set(true);
  }

  protected closeHelp(): void {
    this.showHelpModal.set(false);
    localStorage.setItem(PerformanceInsightInboxComponent.HELP_SEEN_KEY, '1');
  }

  protected onSaveAlertConfig(cfg: PerformanceAlertConfig): void {
    this.store.dispatch(PerformanceInsightActions.saveAlertConfig({ config: cfg }));
  }

  protected isStatusActive(value: PerformanceInsightStatus | undefined): boolean {
    return (this.filter()?.status ?? undefined) === value;
  }

  protected onStatusChange(value: PerformanceInsightStatus | undefined): void {
    this.store.dispatch(PerformanceInsightActions.changeFilter({ patch: { status: value, page: 1 } }));
  }

  protected onSearchSubmit(): void {
    const elementId = this.searchInput().trim();
    this.store.dispatch(
      PerformanceInsightActions.changeFilter({ patch: { elementId: elementId || undefined, page: 1 } }),
    );
  }

  protected onClearSearch(): void {
    this.searchInput.set('');
    this.store.dispatch(PerformanceInsightActions.changeFilter({ patch: { elementId: undefined, page: 1 } }));
  }

  protected onRefresh(): void {
    this.store.dispatch(PerformanceInsightActions.refresh());
  }

  protected onPageChange(page: number): void {
    const p = this.pagination();
    if (!p) return;
    const totalPages = p.totalPages ?? 1;
    if (page < 1 || page > totalPages) return;
    this.store.dispatch(PerformanceInsightActions.changeFilter({ patch: { page } }));
  }

  protected onCardFeedback(insightId: string, feedback: PerformanceFeedback): void {
    this.store.dispatch(PerformanceInsightActions.submitFeedback({ id: insightId, feedback }));
  }

  protected isDiagnosisActive(diagnosis: DiagnosisType | undefined): boolean {
    return this.diagnosisFilter() === diagnosis;
  }

  protected onDiagnosisChange(diagnosis: DiagnosisType | undefined): void {
    this.diagnosisFilter.set(diagnosis);
    this.store.dispatch(PerformanceInsightActions.changeFilter({ patch: { diagnosisType: diagnosis, page: 1 } }));
  }

  protected isTimePresetActive(preset: '24h' | '7d' | '30d' | 'all'): boolean {
    return this.timePreset() === preset;
  }

  protected onTimePresetChange(preset: '24h' | '7d' | '30d' | 'all'): void {
    this.timePreset.set(preset);
    const { from, to } = this.computeTimeRange(preset);
    this.store.dispatch(PerformanceInsightActions.changeFilter({ patch: { from, to, page: 1 } }));
  }

  private computeTimeRange(preset: '24h' | '7d' | '30d' | 'all'): { from?: string; to?: string } {
    if (preset === 'all') return { from: undefined, to: undefined };
    const now = new Date();
    const to = now.toISOString();
    const hours = preset === '24h' ? 24 : preset === '7d' ? 7 * 24 : 30 * 24;
    const from = new Date(now.getTime() - hours * 3600 * 1000).toISOString();
    return { from, to };
  }
}
