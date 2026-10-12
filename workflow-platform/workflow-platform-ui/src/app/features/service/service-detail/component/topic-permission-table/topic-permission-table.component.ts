import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { WorkerStatusStore } from '../../../worker-status.store';

export interface PermissionTableRow {
  readonly topicId: string;
  readonly topicName: string;
  readonly processName: string;
  readonly processKey: string;
  readonly isOrphan: boolean;
  readonly workerCount: number | null;
  readonly grantedAt: string;
  readonly grantedBy: string | null;
  readonly permissionId: string;
}

type WorkerFilter = 'all' | 'has' | 'no';
type SortField = 'grantedAt' | 'topicName' | 'workerCount';

@Component({
  selector: 'app-topic-permission-table',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './topic-permission-table.component.html',
  styleUrl: './topic-permission-table.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TopicPermissionTableComponent {
  private readonly workerStatus = inject(WorkerStatusStore);

  readonly rows = input.required<readonly PermissionTableRow[]>();
  readonly revoking = input<boolean>(false);
  readonly serviceId = input.required<string>();

  readonly revoke = output<string>();

  protected readonly search = signal('');
  protected readonly workerFilter = signal<WorkerFilter>('all');
  protected readonly sortField = signal<SortField>('grantedAt');
  protected readonly sortDir = signal<'asc' | 'desc'>('desc');
  protected readonly page = signal(1);
  protected readonly pageSize = signal(20);

  protected readonly filtered = computed(() => {
    let list = [...this.rows()];
    const term = this.search().trim().toLowerCase();
    const wf = this.workerFilter();

    if (term) {
      list = list.filter((r) => r.topicName.toLowerCase().includes(term) || r.processName.toLowerCase().includes(term));
    }

    const sid = this.serviceId();
    if (wf === 'has') {
      list = list.filter((r) => this.workerStatus.workerCountForTopic(sid, r.topicName) > 0);
    }
    if (wf === 'no') {
      list = list.filter((r) => this.workerStatus.workerCountForTopic(sid, r.topicName) === 0);
    }

    const sf = this.sortField();
    const dir = this.sortDir() === 'asc' ? 1 : -1;

    list.sort((a, b) => {
      if (sf === 'grantedAt') {
        return (new Date(a.grantedAt).getTime() - new Date(b.grantedAt).getTime()) * dir;
      }
      if (sf === 'topicName') return a.topicName.localeCompare(b.topicName) * dir;
      if (sf === 'workerCount') {
        const ca = this.workerStatus.workerCountForTopic(sid, a.topicName);
        const cb = this.workerStatus.workerCountForTopic(sid, b.topicName);
        return (ca - cb) * dir;
      }
      return 0;
    });

    return list;
  });

  protected readonly totalItems = computed(() => this.filtered().length);
  protected readonly totalPages = computed(() => Math.max(1, Math.ceil(this.totalItems() / this.pageSize())));

  protected readonly paged = computed(() => {
    const start = (this.page() - 1) * this.pageSize();
    return this.filtered().slice(start, start + this.pageSize());
  });

  protected onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected onWorkerFilter(filter: WorkerFilter): void {
    this.workerFilter.set(filter);
    this.page.set(1);
  }

  protected onSort(field: SortField): void {
    if (this.sortField() === field) {
      this.sortDir.update((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      this.sortField.set(field);
      this.sortDir.set('desc');
    }
    this.page.set(1);
  }

  protected onPageChange(page: number): void {
    if (page < 1 || page > this.totalPages()) return;
    this.page.set(page);
  }

  protected onPageSizeChange(size: number): void {
    this.pageSize.set(size);
    this.page.set(1);
  }

  protected onRevoke(row: PermissionTableRow): void {
    this.revoke.emit(row.permissionId);
  }

  protected workerBadgeClass(count: number | null): string {
    if (count === null) return 'worker-badge--unknown';
    if (count === 0) return 'worker-badge--offline';
    return 'worker-badge--online';
  }

  protected workerBadgeLabel(count: number | null): string {
    if (count === null) return '—';
    if (count === 0) return '0';
    return String(count);
  }

  protected displayWorkerCount(topicName: string): number {
    return this.workerStatus.workerCountForTopic(this.serviceId(), topicName);
  }
}
