import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  OnDestroy,
  computed,
  inject,
  signal,
  input,
  effect,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, finalize, takeUntil } from 'rxjs';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { AuditLogService } from '../../../../audit/services/audit-log.service';
import { AuditLogResponse } from '../../../../audit/models';

@Component({
  selector: 'app-service-audit-log-panel',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './service-audit-log-panel.component.html',
  styleUrl: './service-audit-log-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceAuditLogPanelComponent implements OnDestroy {
  private readonly auditLogs = inject(AuditLogService);
  private readonly destroy$ = new Subject<void>();

  /** Service ID (UUID) — dùng làm resourceId filter. */
  readonly serviceId = input.required<string>();

  protected readonly items = signal<AuditLogResponse[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly page = signal(1);
  protected readonly pageSize = signal(20);
  protected readonly totalItems = signal(0);

  protected readonly totalPages = computed(() => Math.max(1, Math.ceil(this.totalItems() / this.pageSize())));

  constructor() {
    effect(() => {
      const id = this.serviceId();
      if (id) {
        this.load();
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  load(): void {
    const id = this.serviceId();
    if (!id) return;

    this.loading.set(true);
    this.error.set(null);

    this.auditLogs
      .list({
        page: this.page(),
        pageSize: this.pageSize(),
        resourceType: 'service',
        resourceId: id,
      })
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (res) => {
          this.items.set(res.data ?? []);
          this.totalItems.set(res.pagination?.totalItems ?? 0);
        },
        error: (err) => {
          this.error.set(err?.message || 'Không tải được audit log');
        },
      });
  }

  protected onPageChange(page: number): void {
    if (page < 1 || page > this.totalPages()) return;
    this.page.set(page);
    this.load();
  }
}
