import { Injectable, computed, inject, signal } from '@angular/core';
import { RealtimeService } from '../../core/realtime/realtime.service';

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
 *   - Component merge 2 nguồn qua computed — KHÔNG dispatch HTTP reload
 *     khi WS event đến.
 */
@Injectable({ providedIn: 'root' })
export class ProcessInstanceStatusStore {
  private readonly realtime = inject(RealtimeService);

  private readonly byId = signal<ReadonlyMap<string, InstanceStatusPatch>>(new Map());
  private readonly lastEventState = signal<InstanceStatusChange | null>(null);
  readonly lastEvent = this.lastEventState.asReadonly();
  readonly patches = this.byId.asReadonly();

  constructor() {
    this.realtime.subscribe(TOPIC_INSTANCE_STATUS);

    this.realtime.on<InstanceStatusChange>(TOPIC_INSTANCE_STATUS).subscribe((event) => {
      const p = event.payload;
      if (!p?.instanceId || !p.status) {
        return;
      }

      this.lastEventState.set(p);

      const next = new Map(this.byId());
      next.set(p.instanceId, {
        status: p.status,
        openIncidentCount: typeof p.openIncidentCount === 'number' ? p.openIncidentCount : undefined,
        endTime: p.endTime !== undefined ? p.endTime : undefined,
      });
      this.byId.set(next);
    });
  }

  patchOf(instanceId: string): InstanceStatusPatch | null {
    return this.byId().get(instanceId) ?? null;
  }
}
