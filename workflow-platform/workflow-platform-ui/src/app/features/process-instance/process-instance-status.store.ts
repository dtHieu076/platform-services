import { Injectable, inject, signal } from '@angular/core';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { ProcessInstanceService } from './services/process-instance.service';
import { EnvContextService } from '../../core/context/env-context.service';
import { ProcessInstanceListItemResponse } from './models';

const TOPIC_INSTANCE_STATUS = 'instance.status';

export interface InstanceStatusChange {
  readonly instanceId: string;
  readonly status: string;
  readonly openIncidentCount?: number;
  readonly endTime?: string | null;
  readonly occurredAt: string;
}

export interface InstanceStatusPatch {
  readonly status?: string;
  readonly openIncidentCount?: number;
  readonly endTime?: string | null;
}

/**
 * Store realtime cho danh sách Process Instance.
 *
 * NGUYÊN TẮC:
 *   - HTTP snapshot chỉ chứa field "tĩnh" (id, name, key, version, businessKey,
 *     startTime, startedBy...). Các field này bất biến sau khi instance tạo.
 *   - WS topic `instance.status` chỉ patch 3 field "động": status,
 *     openIncidentCount, endTime.
 *   - Instance MỚI (chưa có trong HTTP list) → fetch chi tiết 1 lần rồi
 *     prepend vào `inserts`. Không reload toàn bộ list.
 */
@Injectable({ providedIn: 'root' })
export class ProcessInstanceStatusStore {
  private readonly realtime = inject(RealtimeService);
  private readonly api = inject(ProcessInstanceService);
  private readonly env = inject(EnvContextService);

  private readonly byId = signal<ReadonlyMap<string, InstanceStatusPatch>>(new Map());
  private readonly insertsState = signal<ProcessInstanceListItemResponse[]>([]);
  private readonly lastEventState = signal<InstanceStatusChange | null>(null);

  readonly lastEvent = this.lastEventState.asReadonly();
  readonly patches = this.byId.asReadonly();
  /** Danh sách instance mới nhận qua WS, chưa xuất hiện trong HTTP list gốc. */
  readonly inserts = this.insertsState.asReadonly();

  /** Guard chống fetch trùng cho cùng 1 instance. */
  private readonly fetching = new Set<string>();
  private readonly pendingInsertIds = new Set<string>();
  private flushTimer: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    this.realtime.subscribe(TOPIC_INSTANCE_STATUS);

    this.realtime.on<InstanceStatusChange>(TOPIC_INSTANCE_STATUS).subscribe((event) => {
      const p = event.payload;
      if (!p?.instanceId || !p.status) return;

      this.lastEventState.set(p);

      const existing = this.byId().get(p.instanceId);
      const newStatus = p.status;
      const newIncident = typeof p.openIncidentCount === 'number' ? p.openIncidentCount : undefined;
      const newEndTime = p.endTime !== undefined ? p.endTime : undefined;
      if (
        existing &&
        existing.status === newStatus &&
        existing.openIncidentCount === newIncident &&
        existing.endTime === newEndTime
      ) {
        return;
      }

      const next = new Map(this.byId());
      next.set(p.instanceId, {
        status: newStatus,
        openIncidentCount: newIncident,
        endTime: newEndTime,
      });
      this.byId.set(next);
    });
  }

  /**
   * Fetch chi tiết 1 instance và prepend vào list `inserts`.
   * Idempotent — gọi nhiều lần cho cùng instance không tạo bản ghi trùng.
   */
  ensureInserted(instanceId: string): void {
    if (!instanceId) return;
    if (this.fetching.has(instanceId)) return;
    if (this.pendingInsertIds.has(instanceId)) return;
    if (this.insertsState().some((i) => i.id === instanceId)) return;

    this.pendingInsertIds.add(instanceId);

    if (!this.flushTimer) {
      this.flushTimer = setTimeout(() => {
        this.flushTimer = null;
        this.flushPendingInserts();
      }, 300);
    }
  }

  private flushPendingInserts(): void {
    const ids = Array.from(this.pendingInsertIds);
    this.pendingInsertIds.clear();

    const chunkSize = 5;
    for (let i = 0; i < ids.length; i += chunkSize) {
      const chunk = ids.slice(i, i + chunkSize);
      setTimeout(() => chunk.forEach((id) => this.fetchAndInsert(id)), (i / chunkSize) * 60);
    }
  }

  private fetchAndInsert(instanceId: string): void {
    if (this.fetching.has(instanceId)) return;
    if (this.insertsState().some((i) => i.id === instanceId)) return;

    this.fetching.add(instanceId);
    this.api.processInstanceGetById(this.env.current(), instanceId, false, false).subscribe({
      next: (res) => {
        const d = res?.data;
        if (!d?.id) {
          this.fetching.delete(instanceId);
          return;
        }

        const row: ProcessInstanceListItemResponse = {
          id: d.id,
          zeebeProcessInstanceKey: d.zeebeProcessInstanceKey,
          processKey: d.processKey,
          processDefinitionId: d.processDefinitionId,
          processName: d.processName,
          processVersion: d.processVersion,
          businessKey: d.businessKey,
          status: d.status,
          startedByType: d.startedByType,
          startedByName: d.startedByName,
          startTime: d.startTime,
          endTime: d.endTime,
          openIncidentCount: d.openIncidents?.length ?? 0,
        };

        // Prepend — item mới nhất lên đầu
        this.insertsState.update((list) => {
          if (list.some((i) => i.id === row.id)) return list;
          return [row, ...list];
        });
        this.fetching.delete(instanceId);
      },
      error: () => {
        this.fetching.delete(instanceId);
      },
    });
  }

  /** Xoá sạch inserts (dùng khi user bấm "Tải lại" hoặc khi filter thay đổi). */
  clearInserts(): void {
    this.insertsState.set([]);
    this.fetching.clear();
    this.pendingInsertIds.clear();
    if (this.flushTimer) {
      clearTimeout(this.flushTimer);
      this.flushTimer = null;
    }
  }

  patchOf(instanceId: string): InstanceStatusPatch | null {
    return this.byId().get(instanceId) ?? null;
  }
}
