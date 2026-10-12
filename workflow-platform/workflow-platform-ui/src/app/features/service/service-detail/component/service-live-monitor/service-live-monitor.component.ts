import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';

import { LiveNodeCoreComponent } from './live-node-core/live-node-core.component';
import { LiveNodeWorkerComponent } from './live-node-worker/live-node-worker.component';
import { LiveStatsCore, LiveStatsTopicRef, ServiceLiveStatsResponse } from '../../../models';
import { WorkerSnapshot } from '../../../worker-status.store';
import { computeBusWidth, resolveLayoutMode, LiveLayoutMode } from '../../utils/layout.util';
import { WorkerLiveDetailPanelComponent } from '../worker-live-detail-panel/worker-live-detail-panel.component';

@Component({
  selector: 'app-service-live-monitor',
  standalone: true,
  imports: [CommonModule, LiveNodeCoreComponent, LiveNodeWorkerComponent, WorkerLiveDetailPanelComponent],
  templateUrl: './service-live-monitor.component.html',
  styleUrl: './service-live-monitor.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceLiveMonitorComponent implements OnDestroy {
  private readonly host = inject(ElementRef<HTMLElement>);

  private readonly monitorElement = viewChild<ElementRef<HTMLElement>>('monitorElement');

  readonly serviceName = input.required<string>();

  readonly liveStats = input<ServiceLiveStatsResponse | null>(null);

  readonly workers = input<readonly WorkerSnapshot[]>([]);

  readonly selectedWorkerId = input<string | null>(null);

  readonly layoutOverride = input<LiveLayoutMode | null>(null);

  readonly highlightedTopic = input<string | null>(null);

  readonly selectWorker = output<string | null>();

  readonly layoutChange = output<LiveLayoutMode | null>();

  protected readonly isFullscreen = signal(false);
  protected readonly selectedWorker = computed<WorkerSnapshot | null>(() => {
    const selectedId = this.selectedWorkerId();

    if (!selectedId) {
      return null;
    }

    return this.workers().find((worker) => worker.workerId === selectedId) ?? null;
  });
  protected readonly fullscreenSupported =
    typeof document !== 'undefined' && typeof document.documentElement.requestFullscreen === 'function';

  protected readonly layoutMode = computed<LiveLayoutMode>(() =>
    resolveLayoutMode(this.workers().length, this.layoutOverride()),
  );

  protected readonly busWidth = computed(() => computeBusWidth(this.workers().length));

  /**
   * Node service phải dùng cùng nguồn worker realtime với pod.
   * Snapshot HTTP chỉ dùng khi chưa có worker realtime.
   */
  protected readonly core = computed<LiveStatsCore | null>(() => {
    const workers = this.workers();
    const snapshot = this.liveStats()?.core ?? null;

    if (workers.length === 0) {
      return snapshot;
    }

    let workerOnlineCount = 0;
    let totalCapacity = 0;
    let totalInFlight = 0;

    for (const worker of workers) {
      if (worker.status === 'online') {
        workerOnlineCount += 1;
      }

      totalCapacity += Math.max(0, worker.maxJobs);
      totalInFlight += Math.max(0, worker.inFlight);
    }

    return {
      workerOnlineCount,
      workerRegisteredCount: snapshot?.workerRegisteredCount ?? workers.length,
      totalCapacity,
      totalInFlight,
      availableSlots: Math.max(0, totalCapacity - totalInFlight),
      pendingJobs: snapshot?.pendingJobs ?? 0,
      oldestPendingCreatedAt: snapshot?.oldestPendingCreatedAt ?? null,
    };
  });

  protected readonly listenedTopics = computed<readonly LiveStatsTopicRef[]>(
    () => this.liveStats()?.service.listenedTopics ?? [],
  );

  protected readonly completed60s = computed(() =>
    (this.liveStats()?.topics ?? []).reduce((total, topic) => total + (topic.completed60s ?? 0), 0),
  );

  protected closeWorkerPanel(): void {
    this.selectWorker.emit(null);
  }
  protected readonly totalInFlight = computed(() =>
    this.workers().reduce((total, worker) => total + Math.max(0, worker.inFlight), 0),
  );

  protected readonly isProcessing = computed(() => this.totalInFlight() > 0);

  private readonly fullscreenChangeListener = (): void => {
    const monitor = this.monitorElement()?.nativeElement ?? null;

    this.isFullscreen.set(document.fullscreenElement === monitor);
  };

  constructor() {
    if (typeof document !== 'undefined') {
      document.addEventListener('fullscreenchange', this.fullscreenChangeListener);
    }
  }

  ngOnDestroy(): void {
    if (typeof document !== 'undefined') {
      document.removeEventListener('fullscreenchange', this.fullscreenChangeListener);
    }
  }

  protected async toggleFullscreen(): Promise<void> {
    if (this.isFullscreen()) {
      await this.exitFullscreen();
      return;
    }

    await this.enterFullscreen();
  }

  protected async enterFullscreen(): Promise<void> {
    if (!this.fullscreenSupported) {
      return;
    }

    const monitor = this.monitorElement()?.nativeElement;

    if (!monitor) {
      return;
    }

    try {
      await monitor.requestFullscreen();
    } catch (error: unknown) {
      console.error('Không thể mở sơ đồ toàn màn hình.', error);
    }
  }

  protected async exitFullscreen(): Promise<void> {
    if (typeof document === 'undefined' || document.fullscreenElement === null) {
      this.isFullscreen.set(false);
      return;
    }

    try {
      await document.exitFullscreen();
    } catch (error: unknown) {
      console.error('Không thể thoát chế độ toàn màn hình.', error);
    }
  }

  protected selectLayout(mode: LiveLayoutMode): void {
    this.layoutChange.emit(mode);
  }

  protected selectAutomaticLayout(): void {
    this.layoutChange.emit(null);
  }

  protected onWorkerSelect(workerId: string | null): void {
    this.selectWorker.emit(workerId);
  }

  protected onContainerKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && this.selectedWorkerId() !== null) {
      this.selectWorker.emit(null);
    }
  }
}
