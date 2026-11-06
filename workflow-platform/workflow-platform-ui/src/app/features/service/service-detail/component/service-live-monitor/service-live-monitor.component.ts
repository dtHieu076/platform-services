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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      #monitorElement
      class="live-monitor"
      [class.live-monitor--fullscreen]="isFullscreen()"
      (keydown)="onContainerKeydown($event)">
      <header class="live-monitor__toolbar">
        <div class="toolbar-title">
          <span class="toolbar-title__label">Service topology</span>
          <span class="toolbar-title__meta">{{ workers().length }} worker instance</span>
        </div>

        <div class="toolbar-actions" role="toolbar" aria-label="Điều khiển sơ đồ">
          <div class="layout-switch" role="group" aria-label="Kiểu bố cục">
            <button type="button" class="chip" [class.chip--active]="layoutOverride() === null" (click)="selectAutomaticLayout()" title="Tự động chọn bố cục">
              Auto
            </button>
            <button type="button" class="chip" [class.chip--active]="layoutMode() === 'hierarchical' && layoutOverride() !== null" (click)="selectLayout('hierarchical')" title="Bố cục phân cấp">
              Hierarchy
            </button>
            <button type="button" class="chip" [class.chip--active]="layoutMode() === 'grid' && layoutOverride() !== null" (click)="selectLayout('grid')" title="Bố cục dạng lưới">
              Grid
            </button>
          </div>

          @if (fullscreenSupported) {
            <button type="button" class="btn btn--secondary btn--sm" (click)="toggleFullscreen()" [attr.aria-label]="isFullscreen() ? 'Thoát chế độ toàn màn hình' : 'Xem sơ đồ toàn màn hình'">
              @if (isFullscreen()) {
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M9 4v5H4M15 4v5h5M9 20v-5H4M15 20v-5h5" />
                </svg>
                <span>Thoát</span>
              } @else {
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5" />
                </svg>
                <span>Toàn màn hình</span>
              }
            </button>
          }
        </div>
      </header>

      <div class="live-monitor__body" [class.live-monitor__body--panel-open]="isFullscreen() && selectedWorker() !== null">
        <div class="live-monitor__viewport">
          @if (core(); as c) {
            @if (layoutMode() === 'hierarchical') {
              <div class="hierarchical">
                <div class="core-area">
                  <app-live-node-core [serviceName]="serviceName()" [core]="c" [listenedTopics]="listenedTopics()" [completed60s]="completed60s()" />
                </div>
                <div class="trunk" [class.active]="isProcessing()"></div>
                <div class="pods-area">
                  <div class="bus" [class.active]="isProcessing()" [style.width.px]="busWidth()"></div>
                  <div class="pods-row">
                    @for (worker of workers(); track worker.workerId) {
                      <div class="pod-slot">
                        <div class="drop" [class.active]="worker.inFlight > 0" [class.dimmed]="highlightedTopic() !== null && (worker.inFlightByTopic.get(highlightedTopic()!) ?? 0) === 0"></div>
                        <app-live-node-worker [worker]="worker" [selected]="selectedWorkerId() === worker.workerId" [highlightedTopic]="highlightedTopic()" (select)="onWorkerSelect($event)" />
                      </div>
                    } @empty {
                      <div class="workers-empty">Chưa có worker instance đang hoạt động</div>
                    }
                  </div>
                </div>
              </div>
            } @else {
              <div class="grid-mode">
                <div class="grid-mode__core">
                  <app-live-node-core [serviceName]="serviceName()" [core]="c" [listenedTopics]="listenedTopics()" [completed60s]="completed60s()" />
                </div>
                <div class="flow-strip-wrap">
                  <div class="flow-strip" [class.active]="isProcessing()">
                    <div class="flow-strip__fill" [style.width.%]="c.totalCapacity > 0 ? (c.totalInFlight / c.totalCapacity) * 100 : 0"></div>
                  </div>
                </div>
                <div class="pods-grid">
                  @for (worker of workers(); track worker.workerId) {
                    <app-live-node-worker [worker]="worker" [selected]="selectedWorkerId() === worker.workerId" [highlightedTopic]="highlightedTopic()" (select)="onWorkerSelect($event)" />
                  } @empty {
                    <div class="workers-empty">Chưa có worker instance đang hoạt động</div>
                  }
                </div>
              </div>
            }
          } @else {
            <div class="live-monitor__loading">
              <div class="spinner"></div>
              <span>Đang tải dữ liệu vận hành...</span>
            </div>
          }
        </div>

        @if (isFullscreen() && selectedWorker(); as worker) {
          <aside class="live-monitor__detail-panel" aria-label="Chi tiết worker instance">
            <app-worker-live-detail-panel [worker]="worker" [serviceId]="worker.serviceId" (close)="closeWorkerPanel()" />
          </aside>
        }
      </div>
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --accent-ink:    #b6430e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
      min-width: 0;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .live-monitor {
      position: relative;
      display: flex;
      flex-direction: column;
      min-width: 0;
      min-height: 360px;
      overflow: hidden;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
    }

    .live-monitor__toolbar {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      min-height: 52px;
      padding: 10px 20px;
      background: var(--surface);
      border-bottom: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    .toolbar-title { display: flex; align-items: baseline; gap: 8px; min-width: 0; }
    .toolbar-title__label { color: var(--ink); font-size: 14px; font-weight: 500; line-height: 1.4; }
    .toolbar-title__meta { color: var(--muted); font-size: 11px; white-space: nowrap; }

    .toolbar-actions { display: flex; align-items: center; justify-content: flex-end; gap: 8px; }

    .layout-switch { display: inline-flex; align-items: center; gap: 4px; padding: 3px; background: var(--surface-soft); border-radius: 7px; }

    .chip {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      height: 26px;
      padding: 0 10px;
      background: transparent;
      border: 1px solid transparent;
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      white-space: nowrap;
      cursor: pointer;
      transition: all 120ms ease;
    }
    .chip:hover:not(.chip--active) { color: var(--ink); background: rgba(255,255,255,0.6); }
    .chip--active { background: var(--ink-strong); color: #ffffff; }
    .chip:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 2px; }

    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 32px;
      padding: 6px 14px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      cursor: pointer;
      transition: all 150ms ease;
    }
    .btn svg { width: 14px; height: 14px; flex-shrink: 0; }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn--secondary { background: var(--surface); color: var(--ink); border-color: var(--line); }
    .btn--secondary:hover { background: var(--surface-soft); border-color: #a8b4c4; }
    .btn--sm { min-height: 32px; padding: 6px 14px; font-size: 11px; }

    .live-monitor__body {
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      flex: 1 1 auto;
      min-width: 0;
      min-height: 0;
      overflow: hidden;
    }

    .live-monitor__viewport {
      position: relative;
      min-width: 0;
      min-height: 0;
      overflow: auto;
      padding: 24px;
      background: var(--surface-soft);
    }

    .live-monitor__detail-panel {
      min-width: 0;
      min-height: 0;
      overflow-y: auto;
      background: var(--surface);
      border-left: 1px solid var(--line);
    }

    /* Hierarchical */
    .hierarchical { display: flex; flex-direction: column; align-items: center; min-width: 0; }
    .core-area { display: flex; justify-content: center; }

    .trunk { width: 2px; height: 32px; background: var(--line); transition: background-color 300ms ease; }
    .trunk.active { background: var(--ink-strong); }

    .pods-area { display: flex; flex-direction: column; align-items: center; width: 100%; min-width: 0; }
    
    .bus { height: 2px; max-width: 100%; background: var(--line); transition: width 300ms ease, background-color 300ms ease; }
    .bus.active { background: var(--ink-strong); }

    .pods-row { display: flex; flex-wrap: wrap; justify-content: center; gap: 24px; width: 100%; padding-top: 0; margin-top: 0; }
    
    .pod-slot { position: relative; padding-top: 24px; }
    
    .drop {
      position: absolute;
      top: 0;
      left: 50%;
      width: 2px;
      height: 24px;
      background: var(--line-soft);
      transform: translateX(-50%);
      transition: background-color 300ms ease, opacity 150ms ease;
    }
    .drop.active {
      background: var(--ink-strong);
      background-image: linear-gradient(180deg, var(--ink-strong) 50%, var(--line-soft) 50%);
      background-size: 2px 8px;
      animation: drop-flow 1s linear infinite;
    }
    .drop.dimmed { opacity: 0.25; }

    @keyframes drop-flow { to { background-position-y: 8px; } }

    /* Grid Mode */
    .grid-mode { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
    .grid-mode__core { display: flex; justify-content: center; }
    .flow-strip-wrap { padding: 0 24px; }
    
    .flow-strip {
      position: relative;
      height: 4px;
      overflow: hidden;
      background: var(--line-soft);
      border-radius: 2px;
    }
    .flow-strip__fill { position: relative; height: 100%; background: var(--ink-strong); border-radius: 2px; transition: width 400ms ease; }
    .flow-strip.active .flow-strip__fill::after {
      position: absolute;
      inset: 0;
      content: '';
      background-image: linear-gradient(90deg, transparent 50%, rgba(255,255,255,0.4) 50%);
      background-size: 8px 100%;
      animation: flow-dash 1s linear infinite;
    }
    @keyframes flow-dash { from { background-position-x: 0; } to { background-position-x: 8px; } }

    .pods-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 12px; padding: 0 24px; }

    /* States */
    .empty-pods, .workers-empty { grid-column: 1 / -1; width: 100%; padding: 40px 20px; color: var(--muted); font-size: 13px; text-align: center; }
    .live-monitor__loading { display: flex; align-items: center; justify-content: center; gap: 12px; min-height: 280px; color: var(--muted); font-size: 13px; }

    .spinner { width: 20px; height: 20px; border: 2px solid var(--line-soft); border-top-color: var(--ink-strong); border-radius: 50%; animation: spin 0.7s linear infinite; }
    @keyframes spin { to { transform: rotate(360deg); } }

    /* Fullscreen */
    .live-monitor--fullscreen {
      width: 100vw;
      height: 100vh;
      max-width: none;
      max-height: none;
      background: var(--surface-soft);
      border: 0;
      border-radius: 0;
    }
    .live-monitor--fullscreen .live-monitor__toolbar { position: relative; z-index: 20; min-height: 58px; padding-inline: 20px; border-bottom: 1px solid var(--line); }
    .live-monitor--fullscreen .live-monitor__body { height: calc(100vh - 58px); }
    .live-monitor--fullscreen .live-monitor__body--panel-open { grid-template-columns: minmax(0, 1fr) 380px; }
    .live-monitor--fullscreen .live-monitor__viewport { height: 100%; padding: 32px; overflow: auto; }
    .live-monitor--fullscreen .live-monitor__detail-panel { width: 380px; height: 100%; border-left: 1px solid var(--line); }
    .live-monitor--fullscreen .hierarchical, .live-monitor--fullscreen .grid-mode { min-height: calc(100vh - 122px); }
    .live-monitor--fullscreen .pods-row { flex-wrap: wrap; justify-content: center; row-gap: 24px; }
    .live-monitor--fullscreen .pods-grid { grid-template-columns: repeat(auto-fit, minmax(180px, 220px)); justify-content: center; }

    @media (max-width: 900px) {
      .live-monitor--fullscreen .live-monitor__body--panel-open { grid-template-columns: minmax(0, 1fr) minmax(280px, 38vw); }
      .live-monitor--fullscreen .live-monitor__detail-panel { width: auto; }
    }

    @media (max-width: 768px) {
      .live-monitor__toolbar { align-items: flex-start; flex-direction: column; }
      .toolbar-actions { width: 100%; justify-content: space-between; }
      .btn--sm span { display: none; }
      .live-monitor__viewport { padding: 16px; }
      .pods-grid { grid-template-columns: 1fr; padding-inline: 0; }
      .flow-strip-wrap { padding-inline: 0; }
      .live-monitor--fullscreen .live-monitor__viewport { padding: 16px; }
      .live-monitor--fullscreen .live-monitor__body--panel-open { grid-template-columns: minmax(0, 1fr); }
      .live-monitor--fullscreen .live-monitor__detail-panel { position: absolute; top: 58px; right: 0; bottom: 0; z-index: 30; width: min(380px, 100vw); height: calc(100vh - 58px); }
    }

    @media (prefers-reduced-motion: reduce) {
      .chip, .btn, .drop, .bus, .trunk, .flow-strip__fill { transition: none; }
      .drop.active, .flow-strip.active .flow-strip__fill::after, .spinner { animation: none; }
    }
  `],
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
    if (!selectedId) return null;
    return this.workers().find((worker) => worker.workerId === selectedId) ?? null;
  });

  protected readonly fullscreenSupported =
    typeof document !== 'undefined' && typeof document.documentElement.requestFullscreen === 'function';

  protected readonly layoutMode = computed<LiveLayoutMode>(() =>
    resolveLayoutMode(this.workers().length, this.layoutOverride()),
  );

  protected readonly busWidth = computed(() => computeBusWidth(this.workers().length));

  protected readonly core = computed<LiveStatsCore | null>(() => {
    const workers = this.workers();
    const snapshot = this.liveStats()?.core ?? null;
    if (workers.length === 0) return snapshot;

    let workerOnlineCount = 0;
    let totalCapacity = 0;
    let totalInFlight = 0;

    for (const worker of workers) {
      if (worker.status === 'online') workerOnlineCount += 1;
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

  protected closeWorkerPanel(): void {
    this.selectWorker.emit(null);
  }

  protected async toggleFullscreen(): Promise<void> {
    if (this.isFullscreen()) {
      await this.exitFullscreen();
      return;
    }
    await this.enterFullscreen();
  }

  protected async enterFullscreen(): Promise<void> {
    if (!this.fullscreenSupported) return;
    const monitor = this.monitorElement()?.nativeElement;
    if (!monitor) return;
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