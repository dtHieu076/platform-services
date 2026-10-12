import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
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
  templateUrl: './service-sdk-versions.component.html',
  styleUrl: './service-sdk-versions.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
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
      if (id) {
        this.load(id);
      }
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
