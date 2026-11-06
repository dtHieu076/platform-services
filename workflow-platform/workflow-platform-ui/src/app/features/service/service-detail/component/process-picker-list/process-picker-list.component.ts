import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ProcessGroup } from '../../../models';

export const ORPHAN_PROCESS_ID = '__orphan__';

export type ProcessParticipationFilter = 'all' | 'joined' | 'not-joined';

@Component({
  selector: 'app-process-picker-list',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="picker-list">
      <div class="picker-list__search">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="11" cy="11" r="8" />
          <path d="M21 21l-4.35-4.35" />
        </svg>
        <input
          type="text"
          placeholder="Tìm quy trình..."
          [value]="searchTerm()"
          (input)="onSearch($event)" />
      </div>

      <div class="picker-list__filters">
        <button
          type="button"
          class="chip"
          [class.chip--active]="participationFilter() === 'all'"
          (click)="onParticipationFilterChange('all')">
          Tất cả ({{ processes().length }})
        </button>
        <button
          type="button"
          class="chip"
          [class.chip--active]="participationFilter() === 'joined'"
          (click)="onParticipationFilterChange('joined')">
          Đã tham gia ({{ joinedCount() }})
        </button>
        <button
          type="button"
          class="chip"
          [class.chip--active]="participationFilter() === 'not-joined'"
          (click)="onParticipationFilterChange('not-joined')">
          Chưa tham gia ({{ notJoinedCount() }})
        </button>
      </div>

      <div class="picker-list__scroll">
        @for (p of filteredProcesses(); track p.processDefinitionId) {
          <button
            type="button"
            class="process-item"
            [class.process-item--selected]="selectedProcessId() === p.processDefinitionId"
            (click)="onSelect(p.processDefinitionId)">
            <div class="process-item__header">
              <span class="process-item__name">{{ p.processName }}</span>
              <span class="version-chip">v{{ p.latestVersion }}</span>
            </div>

            <div class="process-item__meta">
              <span
                class="status-pill"
                [class.status-pill--success]="p.grantedTopics === p.totalTopics && p.totalTopics > 0"
                [class.status-pill--warning]="p.grantedTopics > 0 && p.grantedTopics < p.totalTopics"
                [class.status-pill--muted]="p.grantedTopics === 0">
                Đã cấp {{ p.grantedTopics }}/{{ p.totalTopics }}
              </span>
              @if (p.grantedTopics < p.totalTopics) {
                <span class="warn-chip">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M12 9v3.5M12 17h.01" />
                    <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
                  </svg>
                  <span>{{ p.totalTopics - p.grantedTopics }} chưa cấp</span>
                </span>
              }
            </div>

            <div class="process-item__progress">
              <div class="process-item__progress-bar" [style.width.%]="progressPct(p)"></div>
            </div>
          </button>
        } @empty {
          <div class="picker-list__empty">
            @if (searchTerm() || participationFilter() !== 'all') {
              Không có quy trình khớp bộ lọc
            } @else {
              Environment chưa có quy trình nào
            }
          </div>
        }

        @if (orphanCount() > 0 && !searchTerm() && participationFilter() === 'all') {
          <div class="picker-list__divider"></div>
          <button
            type="button"
            class="process-item process-item--orphan"
            [class.process-item--selected]="selectedProcessId() === ORPHAN_PROCESS_ID"
            (click)="onSelect(ORPHAN_PROCESS_ID)">
            <div class="process-item__header">
              <span class="process-item__name process-item__name--orphan">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                     stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M12 9v3.5M12 17h.01" />
                  <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
                </svg>
                <span>Quyền mồ côi</span>
              </span>
            </div>
            <div class="process-item__meta">
              <span class="dim">{{ orphanCount() }} topic không thuộc process nào</span>
            </div>
          </button>
        }
      </div>
    </div>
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
      --surface-hover: #f3f5f8;
      --success:       #047857;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
      height: 100%;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .picker-list {
      display: flex;
      flex-direction: column;
      height: 100%;
      background: var(--surface);
      border-right: 1px solid var(--line);
    }

    .picker-list__search {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      border-bottom: 1px solid var(--line-soft);
    }

    .picker-list__search svg {
      width: 14px;
      height: 14px;
      color: var(--muted);
      flex-shrink: 0;
    }

    .picker-list__search input {
      flex: 1;
      min-width: 0;
      height: 32px;
      padding: 0 10px;
      background: var(--surface-soft);
      border: 1px solid var(--line);
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 12px;
      color: var(--ink);
      outline: none;
      transition: border-color 150ms var(--easing), background 150ms var(--easing);
    }
    .picker-list__search input::placeholder { color: #7b8798; opacity: 1; }
    .picker-list__search input:focus {
      background: var(--surface);
      border-color: #334b6b;
      box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
    }

    .picker-list__filters {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
      padding: 8px 12px;
      border-bottom: 1px solid var(--line-soft);
    }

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

    .picker-list__scroll {
      flex: 1;
      overflow-y: auto;
      padding: 8px;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    .picker-list__empty {
      padding: 32px 16px;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .picker-list__divider {
      height: 1px;
      background: var(--line-soft);
      margin: 8px 4px;
    }

    .process-item {
      display: flex;
      flex-direction: column;
      gap: 8px;
      padding: 12px;
      background: transparent;
      border: 1px solid transparent;
      border-radius: 7px;
      text-align: left;
      font-family: inherit;
      cursor: pointer;
      transition: all 120ms var(--easing);
    }

    .process-item:hover {
      background: var(--surface-soft);
      border-color: var(--line-soft);
    }

    .process-item--selected {
      background: var(--surface-hover);
      border-color: var(--ink-strong);
    }

    .process-item--selected .process-item__name { color: var(--ink); }

    .process-item--orphan {
      background: #fdf9f0;
      border-color: #f3e5c5;
    }
    .process-item--orphan:hover { background: #fbf3e3; }

    .process-item__header {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      gap: 8px;
    }

    .process-item__name {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      font-weight: 500;
      color: var(--ink);
      line-height: 1.4;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .process-item__name--orphan { color: var(--warning); }
    .process-item__name svg { width: 12px; height: 12px; flex-shrink: 0; }

    .version-chip {
      display: inline-flex;
      align-items: center;
      height: 18px;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 10px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      flex-shrink: 0;
    }

    .process-item__meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
      font-size: 11px;
      line-height: 1.7;
    }

    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      padding: 0;
      background: transparent;
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }
    .status-pill::before {
      content: '';
      display: inline-block;
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .status-pill--success { color: var(--success); }
    .status-pill--warning { color: var(--warning); }
    .status-pill--muted   { color: var(--muted); }

    .warn-chip {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      color: var(--warning);
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
    }
    .warn-chip svg { width: 10px; height: 10px; flex-shrink: 0; }

    .dim { font-size: 11px; color: var(--muted); }

    .process-item__progress {
      height: 3px;
      background: var(--line-soft);
      border-radius: 999px;
      overflow: hidden;
    }

    .process-item__progress-bar {
      height: 100%;
      background: var(--ink-strong);
      border-radius: 999px;
      transition: width 300ms var(--easing);
    }
  `],
})
export class ProcessPickerListComponent {
  readonly processes = input.required<ProcessGroup[]>();
  readonly orphans = input.required<any[]>();
  readonly selectedProcessId = input<string | null>(null);

  readonly processSelected = output<string>();

  protected readonly ORPHAN_PROCESS_ID = ORPHAN_PROCESS_ID;
  protected readonly searchTerm = signal('');
  protected readonly participationFilter = signal<ProcessParticipationFilter>('all');

  protected readonly joinedCount = computed(
    () => this.processes().filter((p) => p.grantedTopics > 0).length,
  );

  protected readonly notJoinedCount = computed(
    () => this.processes().filter((p) => p.grantedTopics === 0).length,
  );

  protected readonly filteredProcesses = computed(() => {
    let list = this.processes();
    const pf = this.participationFilter();
    if (pf === 'joined') list = list.filter((p) => p.grantedTopics > 0);
    else if (pf === 'not-joined') list = list.filter((p) => p.grantedTopics === 0);

    const term = this.searchTerm().trim().toLowerCase();
    if (term) {
      list = list.filter(
        (p) =>
          p.processName.toLowerCase().includes(term) ||
          p.processKey.toLowerCase().includes(term),
      );
    }
    return list;
  });

  protected readonly orphanCount = computed(() => this.orphans().length);

  protected onSearch(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  protected onParticipationFilterChange(filter: ProcessParticipationFilter): void {
    this.participationFilter.set(filter);
  }

  protected onSelect(processId: string): void {
    this.processSelected.emit(processId);
  }

  protected progressPct(p: ProcessGroup): number {
    if (p.totalTopics === 0) return 0;
    return Math.round((p.grantedTopics / p.totalTopics) * 100);
  }
}