import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { AutoFixRateChartComponent } from './auto-fix-rate-chart.component';
import { LlmUsageChartComponent } from './llm-usage-chart.component';
import { MttrChartComponent } from './mttr-chart.component';
import { WrongActionsPanelComponent } from './wrong-actions-panel.component';
import { EvaluationPanelComponent } from './evaluation-panel.component';
import { SelfhealingAnalyticsActions } from '../store/selfhealing-analytics.action';
import { selectSelfhealingAnalyticsState } from '../store/selfhealing-analytics.reducer';
import type {
  SelfhealingAnalyticsState,
  AnalyticsGranularity,
  AnalyticsPreset,
} from '../types/selfhealing-analytics.state';
import { RoiPanelComponent } from './roi-panel.component';
import { AuditExportPanelComponent } from './audit-export-panel.component';

@Component({
  selector: 'app-selfhealing-analytics',
  standalone: true,
  imports: [
    FormsModule,
    TranslatePipe,
    MttrChartComponent,
    AutoFixRateChartComponent,
    LlmUsageChartComponent,
    WrongActionsPanelComponent,
    EvaluationPanelComponent,
    RoiPanelComponent,
    AuditExportPanelComponent,
  ],
  templateUrl: './selfhealing-analytics.component.html',
  styleUrl: './selfhealing-analytics.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SelfhealingAnalyticsComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ selfhealingAnalytics: SelfhealingAnalyticsState }>);
  private readonly state = this.store.selectSignal(selectSelfhealingAnalyticsState);

  protected readonly preset = computed(() => this.state()?.preset ?? '7d');
  protected readonly granularity = computed(() => this.state()?.granularity ?? 'day');
  protected readonly range = computed(() => this.state()?.range);

  protected readonly overview = computed(() => this.state()?.overview ?? null);
  protected readonly mttrPoints = computed(() => this.state()?.mttrPoints ?? []);
  protected readonly autoFixPoints = computed(() => this.state()?.autoFixPoints ?? []);
  protected readonly llmUsagePoints = computed(() => this.state()?.llmUsagePoints ?? []);
  protected readonly wrongActions = computed(() => this.state()?.wrongActions ?? []);
  protected readonly evaluation = computed(() => this.state()?.evaluation ?? null);
  protected readonly evaluationStatus = computed(() => this.state()?.evaluationStatus ?? 'idle');

  protected readonly customFrom = signal('');
  protected readonly customTo = signal('');

  protected readonly presetOptions: readonly AnalyticsPreset[] = ['7d', '30d', '90d', 'custom'];
  protected readonly granularityOptions: readonly AnalyticsGranularity[] = ['hour', 'day', 'week', 'month'];

  protected readonly mttrP50 = computed(() => {
    const p = this.overview()?.mttrP50Seconds;
    return p != null ? this.formatDuration(p) : '—';
  });
  protected readonly mttrP95 = computed(() => {
    const p = this.overview()?.mttrP95Seconds;
    return p != null ? this.formatDuration(p) : '—';
  });
  protected readonly autoFixRate = computed(() => {
    const r = this.overview()?.autoFixRate;
    return r != null ? (r * 100).toFixed(1) + '%' : '—';
  });
  protected readonly wrongActionCount = computed(() => this.overview()?.wrongActionCount ?? 0);
  protected readonly silentErrorCount = computed(() => this.overview()?.silentErrorCount ?? 0);

  ngOnInit(): void {
    this.store.dispatch(SelfhealingAnalyticsActions.loadDashboard());
  }

  ngOnDestroy(): void {
    this.store.dispatch(SelfhealingAnalyticsActions.reset());
  }
  protected readonly roi = computed(() => this.state()?.roi ?? null);

  protected readonly activeTab = signal<'overview' | 'evaluation' | 'roi' | 'audit'>('overview');
  protected setTab(tab: 'overview' | 'evaluation' | 'roi' | 'audit'): void {
    this.activeTab.set(tab);
    if (tab === 'evaluation' && !this.evaluation()) {
      this.store.dispatch(SelfhealingAnalyticsActions.loadEvaluation());
    }
    if (tab === 'roi' && !this.roi()) {
      this.store.dispatch(SelfhealingAnalyticsActions.loadRoi());
    }
    // audit tab tự load trong component
  }
  protected setPreset(preset: AnalyticsPreset): void {
    this.store.dispatch(SelfhealingAnalyticsActions.setPreset({ preset }));
  }

  protected setGranularity(g: AnalyticsGranularity): void {
    this.store.dispatch(SelfhealingAnalyticsActions.setGranularity({ granularity: g }));
  }

  protected applyCustomRange(): void {
    const f = this.customFrom();
    const t = this.customTo();
    if (!f || !t) return;
    this.store.dispatch(
      SelfhealingAnalyticsActions.setRange({
        range: { from: new Date(f).toISOString(), to: new Date(t).toISOString() },
      }),
    );
  }

  protected onRefresh(): void {
    this.store.dispatch(SelfhealingAnalyticsActions.refresh());
  }

  private formatDuration(seconds: number): string {
    if (seconds < 60) return `${Math.round(seconds)}s`;
    if (seconds < 3600) return `${(seconds / 60).toFixed(1)}m`;
    return `${(seconds / 3600).toFixed(1)}h`;
  }
}
