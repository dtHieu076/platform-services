import { Injectable, inject } from '@angular/core';
import { Subject, takeUntil } from 'rxjs';
import { Store } from '@ngrx/store';
import { RealtimeService, RealtimeEvent } from '../../core/realtime/realtime.service';
import { ProcessInstanceDetailActions } from './process-instance-detail/store/process-instance-detail.action';
import { ProcessInstanceDetailState } from './process-instance-detail/types/process-instance-detail.state';

// ==== Topic constants — khớp với BE ====
const TOPIC_ELEMENT_ACTIVATED = 'instance.element.activated';
const TOPIC_ELEMENT_COMPLETED = 'instance.element.completed';
const TOPIC_JOB_COMPLETED = 'instance.job.completed';
const TOPIC_INCIDENT_OPENED = 'instance.incident.opened';
const TOPIC_VARIABLE_UPDATED = 'instance.variable.updated';

/**
 * Facade subscribe tất cả topic realtime của 1 process instance cụ thể.
 *
 * <p>Cách dùng: component detail gọi `connect(instanceId)` trong effect
 * khi instanceId đã resolve, và để `takeUntilDestroyed` tự cleanup.
 *
 * <p>Store này KHÔNG giữ state — nó chỉ map WS event → NgRx action để
 * reducer cập nhật state. Nhờ vậy component vẫn select từ NgRx như cũ.
 */
@Injectable({ providedIn: 'root' })
export class ProcessInstanceRealtimeStore {
  private readonly realtime = inject(RealtimeService);
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);
  private connectedInstanceId: string | null = null;
  private teardown$: Subject<void> | null = null;

  /**
   * Bắt đầu subscribe các topic realtime cho instance.
   * Idempotent — nếu đã connect cho cùng instanceId thì không làm gì.
   */
  connect(instanceId: string): void {
    if (!instanceId) return;
    if (this.connectedInstanceId === instanceId) return;

    // Nếu đang connect cho instance khác → disconnect trước
    this.disconnect();
    this.connectedInstanceId = instanceId;
    this.teardown$ = new Subject<void>();
    const teardown$ = this.teardown$;

    // Đảm bảo WS đã kết nối
    this.realtime.connect();

    // Subscribe 5 topic
    this.realtime.subscribe(TOPIC_ELEMENT_ACTIVATED);
    this.realtime.subscribe(TOPIC_ELEMENT_COMPLETED);
    this.realtime.subscribe(TOPIC_JOB_COMPLETED);
    this.realtime.subscribe(TOPIC_INCIDENT_OPENED);
    this.realtime.subscribe(TOPIC_VARIABLE_UPDATED);

    // Bind listeners với filter theo instanceId
    this.bindElementActivated(instanceId, teardown$);
    this.bindElementCompleted(instanceId, teardown$);
    this.bindJobCompleted(instanceId, teardown$);
    this.bindIncidentOpened(instanceId, teardown$);
    this.bindVariableUpdated(instanceId, teardown$);
  }

  disconnect(): void {
    this.teardown$?.next();
    this.teardown$?.complete();
    this.teardown$ = null;
    this.connectedInstanceId = null;
    this.store.dispatch(ProcessInstanceDetailActions.realtimeReset());
  }

  // ==========================================================================
  // Topic bindings
  // ==========================================================================

  private bindElementActivated(instanceId: string, destroy$: Subject<void>): void {
    this.realtime
      .on<any>(TOPIC_ELEMENT_ACTIVATED)
      .pipe(takeUntil(destroy$))
      .subscribe((evt: RealtimeEvent) => {
        const p = evt.payload;
        if (p['instanceId'] !== instanceId) return;

        this.store.dispatch(
          ProcessInstanceDetailActions.realtimeElementActivated({
            instanceId,
            elementId: String(p['elementId'] ?? ''),
            elementName: (p['elementName'] as string) ?? null, // ← thêm
            elementType: (p['elementType'] as string) ?? null, // ← thêm
            elementInstanceKey: (p['elementInstanceKey'] as number) ?? null,
          }),
        );
      });
  }

  private bindElementCompleted(instanceId: string, destroy$: Subject<void>): void {
    this.realtime
      .on<any>(TOPIC_ELEMENT_COMPLETED)
      .pipe(takeUntil(destroy$))
      .subscribe((evt: RealtimeEvent) => {
        const p = evt.payload;
        if (p['instanceId'] !== instanceId) return;

        const elementId = String(p['elementId'] ?? '');
        const state = (p['state'] === 'terminated' ? 'terminated' : 'completed') as 'completed' | 'terminated';

        this.store.dispatch(
          ProcessInstanceDetailActions.realtimeElementCompleted({
            instanceId,
            elementId,
            elementName: (p['elementName'] as string) ?? null, // ← thêm
            elementType: (p['elementType'] as string) ?? null, // ← thêm
            elementInstanceKey: (p['elementInstanceKey'] as number) ?? null,
            state,
          }),
        );

        if (state === 'completed') {
          setTimeout(() => {
            this.store.dispatch(ProcessInstanceDetailActions.realtimeClearFlash({ elementId }));
          }, 1500);
        }
      });
  }

  private bindJobCompleted(instanceId: string, destroy$: Subject<void>): void {
    this.realtime
      .on<any>(TOPIC_JOB_COMPLETED)
      .pipe(takeUntil(destroy$))
      .subscribe((evt: RealtimeEvent) => {
        const p = evt.payload;
        if (p['instanceId'] !== instanceId) return;

        this.store.dispatch(
          ProcessInstanceDetailActions.realtimeJobCompleted({
            instanceId,
            event: {
              jobKey: Number(p['jobKey'] ?? 0),
              elementId: (p['elementId'] as string) ?? null,
              elementInstanceKey: (p['elementInstanceKey'] as number) ?? null,
              topicName: (p['topicName'] as string) ?? null,
              workerInstanceId: (p['workerInstanceId'] as string) ?? null,
              workerServiceId: (p['workerServiceId'] as string) ?? null,
              workerServiceName: (p['workerServiceName'] as string) ?? null,
              success: Boolean(p['success']),
              errorMessage: (p['errorMessage'] as string) ?? null,
              durationMs: (p['durationMs'] as number) ?? null,
              occurredAt: String(p['occurredAt'] ?? new Date().toISOString()),
            },
          }),
        );
      });
  }

  private bindIncidentOpened(instanceId: string, destroy$: Subject<void>): void {
    this.realtime
      .on<any>(TOPIC_INCIDENT_OPENED)
      .pipe(takeUntil(destroy$))
      .subscribe((evt: RealtimeEvent) => {
        const p = evt.payload;
        if (p['instanceId'] !== instanceId) return;

        this.store.dispatch(
          ProcessInstanceDetailActions.realtimeIncidentOpened({
            instanceId,
            event: {
              incidentId: String(p['incidentId'] ?? ''),
              incidentType: (p['incidentType'] as string) ?? null,
              elementId: (p['elementId'] as string) ?? null,
              elementInstanceKey: (p['elementInstanceKey'] as number) ?? null,
              message: (p['message'] as string) ?? null,
              occurredAt: String(p['occurredAt'] ?? new Date().toISOString()),
            },
          }),
        );
      });
  }

  private bindVariableUpdated(instanceId: string, destroy$: Subject<void>): void {
    this.realtime
      .on<any>(TOPIC_VARIABLE_UPDATED)
      .pipe(takeUntil(destroy$))
      .subscribe((evt: RealtimeEvent) => {
        const p = evt.payload;
        if (p['instanceId'] !== instanceId) return;

        this.store.dispatch(
          ProcessInstanceDetailActions.realtimeVariableUpdated({
            instanceId,
            event: {
              variableName: String(p['variableName'] ?? ''),
              newValue: p['newValue'],
              scopeElementInstanceKey: (p['scopeElementInstanceKey'] as number) ?? null,
              occurredAt: String(p['occurredAt'] ?? new Date().toISOString()),
            },
          }),
        );
      });
  }
}
