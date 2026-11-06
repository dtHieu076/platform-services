import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  inject,
  input,
  signal,
  effect,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, finalize, takeUntil } from 'rxjs';
import { WorkerService } from '../../../services/worker.service';
import { WorkerResponse } from '../../../models';

interface VersionBucket {
  readonly version: string;
  readonly count: number;
  readonly percentage: number;
}

@Component({
  selector: 'app-service-sdk-versions',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel" aria-label="Phân bố phiên bản SDK">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Phiên bản SDK đang chạy</h3>
          <p class="panel__hint">Phân bố worker instance theo phiên bản SDK</p>
        </div>
      </header>

      <div class="panel__body">
        @if (loading()) {
          <div class="state-card state-card--loading">
            <div class="spinner spinner--sm"></div>
            <p>Đang tải...</p>
          </div>
        } @else if (buckets().length === 0) {
          <div class="state-card state-card--empty">
            <svg class="empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
            </svg>
            <p>Không có worker nào hoạt động</p>
          </div>
        } @else {
          <ul class="version-list">
            @for (b of buckets(); track b.version) {
              <li class="version-row">
                <span class="version-row__label">{{ b.version }}</span>
                <div class="version-row__bar-track">
                  <div class="version-row__bar" [style.width.%]="barWidth(b)"></div>
                </div>
                <span class="version-row__count">{{ b.count }} {{ b.count === 1 ? 'pod' : 'pods' }}</span>
                <span class="version-row__pct">{{ formatPct(b.percentage) }}</span>
              </li>
            }
          </ul>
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
      --font-sans:    'Be Vietnam Pro', sans-serif;
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .panel {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      overflow: hidden;
    }

    .panel__header {
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
    }

    .panel__title-group { display: flex; flex-direction: column; gap: 4px; }

    .panel__title {
      margin: 0;
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
    }

    .panel__hint {
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
    }

    .panel__body { padding: 20px 24px; }

    .state-card {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 32px 20px;
      text-align: center;
    }
    .state-card p { margin: 0; font-size: 13px; color: var(--muted); line-height: 1.7; }
    .empty-icon { width: 28px; height: 28px; color: var(--muted); opacity: 0.5; }

    .spinner {
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    .spinner--sm { width: 18px; height: 18px; }
    @keyframes spin { to { transform: rotate(360deg); } }

    .version-list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }

    .version-row {
      display: grid;
      grid-template-columns: 100px 1fr 80px 40px;
      gap: 12px;
      align-items: center;
      font-size: 12px;
    }

    .version-row__label {
      display: inline-flex;
      justify-content: center;
      padding: 2px 8px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
    }

    .version-row__bar-track {
      height: 6px;
      background: var(--line-soft);
      border-radius: 999px;
      overflow: hidden;
    }

    .version-row__bar {
      height: 100%;
      background: var(--ink-strong);
      border-radius: 999px;
      transition: width 300ms cubic-bezier(0.16, 1, 0.3, 1);
    }

    .version-row__count {
      color: var(--ink);
      font-weight: 500;
      text-align: right;
      font-variant-numeric: tabular-nums;
    }

    .version-row__pct {
      color: var(--muted);
      text-align: right;
      font-variant-numeric: tabular-nums;
    }
  `],
})
export class ServiceSdkVersionsComponent implements OnDestroy {
  private readonly workers = inject(WorkerService);
  private readonly destroy$ = new Subject<void>();

  readonly serviceId = input.required<string>();

  protected readonly loading = signal(false);
  protected readonly buckets = signal<VersionBucket[]>([]);

  protected readonly maxCount = computed(() => {
    const list = this.buckets();
    return list.length === 0 ? 0 : Math.max(...list.map((b) => b.count));
  });

  constructor() {
    effect(() => {
      const id = this.serviceId();
      if (id) this.load(id);
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private load(serviceId: string): void {
    this.loading.set(true);
    this.workers
      .listByService(serviceId)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (res: any) => this.aggregate(res?.data ?? []),
        error: () => this.buckets.set([]),
      });
  }

  private aggregate(workers: WorkerResponse[]): void {
    if (workers.length === 0) {
      this.buckets.set([]);
      return;
    }

    const counter = new Map<string, number>();
    for (const w of workers) {
      const version = (w as any)?.metadata?.version ?? 'unknown';
      counter.set(version, (counter.get(version) ?? 0) + 1);
    }

    const total = workers.length;
    const buckets: VersionBucket[] = Array.from(counter.entries())
      .map(([version, count]) => ({
        version,
        count,
        percentage: count / total,
      }))
      .sort((a, b) => b.count - a.count);

    this.buckets.set(buckets);
  }

  protected barWidth(bucket: VersionBucket): number {
    const max = this.maxCount();
    return max === 0 ? 0 : (bucket.count / max) * 100;
  }

  protected formatPct(value: number): string {
    return `${(value * 100).toFixed(0)}%`;
  }
}