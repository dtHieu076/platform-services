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
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div class="panel__title-group">
          <h3 class="panel__title">Quyền đã cấp</h3>
          <p class="panel__hint">{{ totalItems() }} topic</p>
        </div>

        <div class="panel__toolbar">
          <div class="search-input">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="11" cy="11" r="8" />
              <path d="M21 21l-4.35-4.35" />
            </svg>
            <input
              type="text"
              placeholder="Tìm topic / process..."
              [value]="search()"
              (input)="onSearch($event)" />
          </div>

          <div class="chip-group">
            <button type="button" class="chip"
                    [class.chip--active]="workerFilter() === 'all'"
                    (click)="onWorkerFilter('all')">
              Tất cả
            </button>
            <button type="button" class="chip"
                    [class.chip--active]="workerFilter() === 'has'"
                    (click)="onWorkerFilter('has')">
              Có worker
            </button>
            <button type="button" class="chip"
                    [class.chip--active]="workerFilter() === 'no'"
                    (click)="onWorkerFilter('no')">
              Không worker
            </button>
          </div>
        </div>
      </header>

      <div class="table-wrapper">
        <table class="data-table">
          <thead>
            <tr>
              <th class="sortable" (click)="onSort('topicName')">
                <span class="th-sort">
                  Topic
                  @if (sortField() === 'topicName') {
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path [attr.d]="sortDir() === 'asc' ? 'M7 15l5 5 5-5M7 9l5-5 5 5' : 'M7 9l5 5 5-5M7 15l5 5 5 5'" />
                    </svg>
                  }
                </span>
              </th>
              <th>Process</th>
              <th class="sortable" (click)="onSort('workerCount')">
                <span class="th-sort">
                  Worker
                  @if (sortField() === 'workerCount') {
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path [attr.d]="sortDir() === 'asc' ? 'M7 15l5 5 5-5M7 9l5-5 5 5' : 'M7 9l5 5 5-5M7 15l5 5 5 5'" />
                    </svg>
                  }
                </span>
              </th>
              <th class="sortable" (click)="onSort('grantedAt')">
                <span class="th-sort">
                  Đã cấp
                  @if (sortField() === 'grantedAt') {
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path [attr.d]="sortDir() === 'asc' ? 'M7 15l5 5 5-5M7 9l5-5 5 5' : 'M7 9l5 5 5-5M7 15l5 5 5 5'" />
                    </svg>
                  }
                </span>
              </th>
              <th class="text-right"></th>
            </tr>
          </thead>
          <tbody>
            @for (row of paged(); track row.permissionId) {
              <tr>
                <td><span class="code-inline">{{ row.topicName }}</span></td>
                <td>
                  @if (row.isOrphan) {
                    <span class="status-pill status-pill--warning">
                      <span class="status-pill__dot" aria-hidden="true"></span>
                      Orphan
                    </span>
                  } @else {
                    <span class="cell-text">{{ row.processName }}</span>
                  }
                </td>
                <td>
                  @let wc = displayWorkerCount(row.topicName);
                  <span class="status-pill"
                        [class.status-pill--success]="wc > 0"
                        [class.status-pill--muted]="wc === 0">
                    <span class="status-pill__dot" aria-hidden="true"></span>
                    {{ wc }}
                  </span>
                </td>
                <td><span class="time-cell">{{ row.grantedAt | dateRelative }}</span></td>
                <td class="text-right">
                  <button
                    type="button"
                    class="link-action link-action--danger"
                    [disabled]="revoking()"
                    (click)="onRevoke(row)">
                    Thu hồi
                  </button>
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="5" class="empty-row">
                  @if (search() || workerFilter() !== 'all') {
                    Không có quyền nào khớp filter
                  } @else {
                    Chưa có quyền topic nào được cấp
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (totalItems() > 0) {
        <footer class="panel__footer">
          <div class="pagination">
            <div class="pagination__info">
              Trang <strong>{{ page() }}</strong> / {{ totalPages() }}
              <span class="sep">·</span>
              {{ totalItems() }} bản ghi
            </div>
            <div class="pagination__actions">
              <select
                class="page-size-select"
                [value]="pageSize()"
                (change)="onPageSizeChange(+$any($event.target).value)">
                <option [value]="20">20 / trang</option>
                <option [value]="50">50 / trang</option>
                <option [value]="100">100 / trang</option>
              </select>
              <button type="button" class="btn btn--secondary btn--sm"
                      [disabled]="page() <= 1" (click)="onPageChange(page() - 1)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                     stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M15 18l-6-6 6-6" />
                </svg>
              </button>
              <button type="button" class="btn btn--secondary btn--sm"
                      [disabled]="page() >= totalPages()" (click)="onPageChange(page() + 1)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                     stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M9 18l6-6-6-6" />
                </svg>
              </button>
            </div>
          </div>
        </footer>
      }
    </section>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --danger:        #b91c1c;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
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
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      padding: 20px 24px;
      border-bottom: 1px solid var(--line-soft);
      flex-wrap: wrap;
    }

    .panel__title-group { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }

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

    .panel__toolbar {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }

    .search-input {
      position: relative;
      display: flex;
      align-items: center;
    }

    .search-input svg {
      position: absolute;
      left: 10px;
      width: 12px;
      height: 12px;
      color: var(--muted);
      pointer-events: none;
    }

    .search-input input {
      width: 200px;
      height: 32px;
      padding: 0 10px 0 30px;
      background: var(--surface-soft);
      border: 1px solid var(--line);
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      color: var(--ink);
      outline: none;
      transition: all 150ms var(--easing);
    }
    .search-input input::placeholder { color: #7b8798; opacity: 1; }
    .search-input input:focus {
      background: var(--surface);
      border-color: #334b6b;
      box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
    }

    .chip-group { display: flex; gap: 4px; }

    .chip {
      display: inline-flex;
      align-items: center;
      height: 26px;
      padding: 0 10px;
      background: var(--surface-soft);
      border: 1px solid transparent;
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      white-space: nowrap;
      cursor: pointer;
      transition: all 120ms var(--easing);
    }
    .chip:hover { border-color: var(--line); color: var(--ink); }
    .chip--active {
      background: var(--ink-strong);
      border-color: var(--ink-strong);
      color: #ffffff;
    }
    .chip:focus-visible {
      outline: 2px solid var(--accent-ink);
      outline-offset: 2px;
    }

    .table-wrapper { overflow-x: auto; }

    .data-table {
      width: 100%;
      min-width: 720px;
      border-collapse: collapse;
      font-size: 12px;
    }

    .data-table th {
      padding: 12px 24px;
      text-align: left;
      font-size: 10px;
      font-weight: 500;
      text-transform: none;
      letter-spacing: 0;
      color: var(--muted);
      background: var(--surface-soft);
      border-bottom: 1px solid var(--line);
      white-space: nowrap;
    }

    .data-table th.text-right { text-align: right; }

    .data-table td {
      padding: 12px 24px;
      border-bottom: 1px solid var(--line-soft);
      color: var(--ink);
      vertical-align: middle;
    }

    .data-table td.text-right { text-align: right; }

    .data-table tbody tr:last-child td { border-bottom: none; }
    .data-table tbody tr:hover { background: var(--surface-soft); }

    .th-sort {
      display: inline-flex;
      align-items: center;
      gap: 4px;
    }
    .th-sort svg { width: 10px; height: 10px; color: var(--ink-strong); }

    .sortable { cursor: pointer; user-select: none; }
    .sortable:hover { color: var(--ink); }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    .cell-text { font-size: 12px; color: var(--ink); line-height: 1.7; }

    .time-cell {
      font-size: 11px;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 0;
      background: transparent;
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
      font-variant-numeric: tabular-nums;
    }
    .status-pill__dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .status-pill--success { color: var(--success); }
    .status-pill--warning { color: var(--warning); }
    .status-pill--muted   { color: var(--muted); }

    .link-action {
      display: inline-flex;
      align-items: center;
      padding: 4px 0;
      background: transparent;
      border: 0;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--accent-ink);
      cursor: pointer;
      transition: color 150ms var(--easing);
    }
    .link-action--danger { color: var(--danger); }
    .link-action:hover:not(:disabled) { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible {
      outline: 2px solid var(--accent-ink);
      outline-offset: 3px;
      border-radius: 4px;
    }
    .link-action:disabled { opacity: 0.5; cursor: not-allowed; }

    .empty-row {
      padding: 60px 24px !important;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .panel__footer {
      padding: 12px 24px;
      border-top: 1px solid var(--line-soft);
      background: var(--surface);
    }

    .pagination {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }

    .pagination__info {
      font-size: 12px;
      color: var(--muted);
      line-height: 1.7;
    }
    .pagination__info strong {
      color: var(--ink);
      font-weight: 500;
      font-variant-numeric: tabular-nums;
    }
    .sep { color: var(--line); margin: 0 4px; }

    .pagination__actions { display: flex; gap: 6px; align-items: center; }

    .page-size-select {
      height: 28px;
      padding: 0 24px 0 8px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      color: var(--ink);
      cursor: pointer;
      outline: none;
      appearance: none;
      background-image:
        linear-gradient(45deg, transparent 50%, var(--muted) 50%),
        linear-gradient(135deg, var(--muted) 50%, transparent 50%);
      background-position:
        calc(100% - 12px) 50%,
        calc(100% - 7px) 50%;
      background-size: 4px 4px;
      background-repeat: no-repeat;
    }

    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 28px;
      padding: 4px 10px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      line-height: 1.7;
      cursor: pointer;
      transition: all 150ms var(--easing);
    }
    .btn svg { width: 12px; height: 12px; flex-shrink: 0; }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }
  `],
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
      list = list.filter(
        (r) =>
          r.topicName.toLowerCase().includes(term) ||
          r.processName.toLowerCase().includes(term),
      );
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
  protected readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.totalItems() / this.pageSize())),
  );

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

  protected displayWorkerCount(topicName: string): number {
    return this.workerStatus.workerCountForTopic(this.serviceId(), topicName);
  }
}