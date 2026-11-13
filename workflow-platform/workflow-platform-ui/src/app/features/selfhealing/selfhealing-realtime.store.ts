import { Injectable, inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { Subject } from 'rxjs';
import { debounceTime, takeUntil } from 'rxjs/operators';
import { PerformanceInsightActions } from './performance-insight/store/performance-insight.action';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { FailureDetailActions } from './failure-detail/store/failure-detail.action';
import { FailureInboxActions } from './failure-inbox/store/failure-inbox.action';

const TOPIC_FAILURE_DETECTED = 'failure.detected';
const TOPIC_FAILURE_DIAGNOSED = 'failure.diagnosed';
const TOPIC_APPROVAL_REQUESTED = 'approval.requested';
const TOPIC_REMEDIATION_SUCCEEDED = 'remediation.succeeded';
const TOPIC_REMEDIATION_FAILED = 'remediation.failed';
const TOPIC_FAILURE_RESOLVED = 'failure.resolved';
const TOPIC_PERFORMANCE_INSIGHT_CREATED = 'performance.insight.created';
const TOPIC_PERFORMANCE_INSIGHT_FEEDBACK = 'performance.insight.feedback';

const ALL_TOPICS: readonly string[] = [
  TOPIC_FAILURE_DETECTED,
  TOPIC_FAILURE_DIAGNOSED,
  TOPIC_APPROVAL_REQUESTED,
  TOPIC_REMEDIATION_SUCCEEDED,
  TOPIC_REMEDIATION_FAILED,
  TOPIC_FAILURE_RESOLVED,
  TOPIC_PERFORMANCE_INSIGHT_CREATED,
  TOPIC_PERFORMANCE_INSIGHT_FEEDBACK,
];

interface RealtimePayload {
  readonly failureId?: string;
}

@Injectable({ providedIn: 'root' })
export class SelfhealingRealtimeStore {
  private readonly realtime = inject(RealtimeService);
  private readonly inboxStore = inject(Store<{ failureInbox: unknown }>);
  private readonly detailStore = inject(Store<{ failureDetail: { currentId: string | null } }>);
  private readonly perfStore = inject(Store<{ performanceInsight: unknown }>);

  private currentTeardown: Subject<void> | null = null;

  startForInbox(): void {
    this.teardown();
    const t = new Subject<void>();
    this.currentTeardown = t;
    this.realtime.connect();
    this.subscribeAll();

    // Event stream (coalesce burst → 1 reload)
    for (const topic of [TOPIC_FAILURE_DETECTED, TOPIC_FAILURE_DIAGNOSED, TOPIC_FAILURE_RESOLVED]) {
      this.realtime
        .on<RealtimePayload>(topic)
        .pipe(debounceTime(400), takeUntil(t))
        .subscribe(() => {
          this.inboxStore.dispatch(FailureInboxActions.loadList({}));
        });
    }
  }

  startForDetail(failureId: string): void {
    this.teardown();
    if (!failureId) return;
    const t = new Subject<void>();
    this.currentTeardown = t;
    this.realtime.connect();
    this.subscribeAll();

    const relevant = [
      TOPIC_FAILURE_DIAGNOSED,
      TOPIC_APPROVAL_REQUESTED,
      TOPIC_REMEDIATION_SUCCEEDED,
      TOPIC_REMEDIATION_FAILED,
      TOPIC_FAILURE_RESOLVED,
    ];

    for (const topic of relevant) {
      this.realtime
        .on<RealtimePayload>(topic)
        .pipe(takeUntil(t))
        .subscribe((evt) => {
          if (evt.payload?.failureId && evt.payload.failureId !== failureId) return;
          this.detailStore.dispatch(FailureDetailActions.refresh());
        });
    }
  }

  startForPerformanceInsights(): void {
    this.teardown();
    const t = new Subject<void>();
    this.currentTeardown = t;
    this.realtime.connect();
    this.subscribeAll();

    this.realtime
      .on<{ insightId: string }>(TOPIC_PERFORMANCE_INSIGHT_CREATED)
      .pipe(debounceTime(500), takeUntil(t))
      .subscribe(() => {
        this.perfStore.dispatch(PerformanceInsightActions.refresh());
      });

    this.realtime
      .on<{ insightId: string }>(TOPIC_PERFORMANCE_INSIGHT_FEEDBACK)
      .pipe(debounceTime(500), takeUntil(t))
      .subscribe(() => {
        this.perfStore.dispatch(PerformanceInsightActions.refresh());
      });
  }

  stop(): void {
    this.teardown();
  }

  private subscribeAll(): void {
    for (const topic of ALL_TOPICS) this.realtime.subscribe(topic);
  }

  private teardown(): void {
    this.currentTeardown?.next();
    this.currentTeardown?.complete();
    this.currentTeardown = null;
  }
}
