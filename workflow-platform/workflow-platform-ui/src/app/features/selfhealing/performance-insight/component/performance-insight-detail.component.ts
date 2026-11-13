import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { DiagnosisBadgeComponent } from './diagnosis-badge.component';
import { SignalBreakdownPanelComponent } from './signal-breakdown-panel.component';
import { CorrelatedChangesTimelineComponent } from './correlated-changes-timeline.component';
import { FeedbackPanelComponent } from './feedback-panel.component';
import { PerformanceInsightActions } from '../store/performance-insight.action';
import { selectPerformanceInsightState } from '../store/performance-insight.reducer';
import type { PerformanceInsightState } from '../types/performance-insight.state';
import type { PerformanceFeedback, PerformanceInsightStatus } from '../../models';

@Component({
  selector: 'app-performance-insight-detail',
  standalone: true,
  imports: [
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    DiagnosisBadgeComponent,
    SignalBreakdownPanelComponent,
    CorrelatedChangesTimelineComponent,
    FeedbackPanelComponent,
  ],
  templateUrl: './performance-insight-detail.component.html',
  styleUrl: './performance-insight-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PerformanceInsightDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(Store<{ performanceInsight: PerformanceInsightState }>);
  private readonly state = this.store.selectSignal(selectPerformanceInsightState);

  protected readonly detail = computed(() => this.state()?.detail ?? null);
  protected readonly status = computed(() => this.state()?.detailStatus ?? 'idle');
  protected readonly error = computed(() => this.state()?.detailError);
  protected readonly feedbackSubmitting = computed(() => this.state()?.feedbackStatus === 'loading');
  protected readonly feedbackError = computed(() => this.state()?.feedbackError?.message ?? null);
  protected readonly lastFeedback = computed(() => {
    const last = this.state()?.lastFeedbackSubmitted;
    const detail = this.detail();
    if (!last || !detail || last.insightId !== detail.id) return null;
    return last.feedback;
  });

  protected readonly statusLabelKey = computed(() => statusKey(this.detail()?.status ?? 'NEW'));
  protected readonly statusTone = computed(() => statusTone(this.detail()?.status ?? 'NEW'));
  protected readonly isTerminal = computed(() => {
    const s = this.detail()?.status;
    return s === 'ACTIONED' || s === 'DISMISSED' || s === 'FALSE_ALARM';
  });

  private id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id') ?? '';
    if (this.id) {
      this.store.dispatch(PerformanceInsightActions.loadDetail({ id: this.id }));
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(PerformanceInsightActions.reset());
  }

  protected onRefresh(): void {
    if (this.id) {
      this.store.dispatch(PerformanceInsightActions.loadDetail({ id: this.id }));
    }
  }

  protected onFeedback(feedback: PerformanceFeedback): void {
    if (!this.id) return;
    this.store.dispatch(PerformanceInsightActions.submitFeedback({ id: this.id, feedback }));
  }

  protected windowMinutes(): number {
    const d = this.detail();
    if (!d) return 0;
    const start = new Date(d.timeWindowStart).getTime();
    const end = new Date(d.timeWindowEnd).getTime();
    return Math.round((end - start) / 60_000);
  }
}

function statusKey(status: PerformanceInsightStatus): string {
  switch (status) {
    case 'NEW':
      return 'selfhealing.performance.status.new';
    case 'ACKNOWLEDGED':
      return 'selfhealing.performance.status.acknowledged';
    case 'ACTIONED':
      return 'selfhealing.performance.status.actioned';
    case 'DISMISSED':
      return 'selfhealing.performance.status.dismissed';
    case 'FALSE_ALARM':
      return 'selfhealing.performance.status.falseAlarm';
    default:
      return '';
  }
}

function statusTone(status: PerformanceInsightStatus): string {
  switch (status) {
    case 'NEW':
    case 'ACKNOWLEDGED':
      return 'active';
    case 'ACTIONED':
      return 'success';
    case 'DISMISSED':
      return 'neutral';
    case 'FALSE_ALARM':
      return 'danger';
    default:
      return 'neutral';
  }
}
