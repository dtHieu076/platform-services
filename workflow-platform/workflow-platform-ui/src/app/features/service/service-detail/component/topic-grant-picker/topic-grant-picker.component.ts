import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import {
  GroupedPermissionWorkerFilter,
  OrphanGroup,
  ProcessGroup,
  TopicItem,
} from '../../../models';
import { ORPHAN_PROCESS_ID } from '../process-picker-list/process-picker-list.component';
import { WorkerStatusStore } from '../../../worker-status.store';

@Component({
  selector: 'app-topic-grant-picker',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="picker">
      @if (!selectedProcessId()) {
        <div class="picker__empty">
          <div class="picker__empty-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M19 12H5M12 19l-7-7 7-7" />
            </svg>
          </div>
          <p class="picker__empty-title">Chọn một quy trình</p>
          <p class="picker__empty-desc">Topic của quy trình sẽ hiện ở đây để bạn cấp quyền</p>
        </div>
      } @else {
        <header class="picker__header">
          @if (isOrphanMode()) {
            <h3 class="picker__title picker__title--orphan">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                   stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M12 9v3.5M12 17h.01" />
                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
              </svg>
              <span>Quyền mồ côi</span>
            </h3>
            <p class="picker__subtitle">{{ visibleOrphans().length }} topic không thuộc process nào</p>
          } @else if (process(); as p) {
            <h3 class="picker__title">{{ p.processName }}</h3>
            <p class="picker__subtitle">
              <span class="code-inline">{{ p.processKey }}</span>
              <span class="dot-sep">·</span>
              <span>v{{ p.latestVersion }}</span>
              <span class="dot-sep">·</span>
              <span>{{ p.processStatus }}</span>
            </p>
          }
        </header>

        <div class="picker__toolbar">
          <div class="picker__filter-group">
            <span class="picker__filter-label">Worker:</span>
            <button
              type="button"
              class="chip"
              [class.chip--active]="workerFilter() === 'all'"
              (click)="onFilterChange('all')">
              Tất cả
            </button>
            <button
              type="button"
              class="chip"
              [class.chip--active]="workerFilter() === 'has'"
              (click)="onFilterChange('has')">
              Có worker
            </button>
            <button
              type="button"
              class="chip"
              [class.chip--active]="workerFilter() === 'no'"
              (click)="onFilterChange('no')">
              Không worker
            </button>
          </div>

          @if (!isOrphanMode() && unGrantedVisibleIds().length > 0) {
            <button type="button" class="link-action" (click)="onToggleAll()">
              {{ allVisibleSelected() ? 'Bỏ chọn tất cả' : 'Chọn tất cả chưa cấp (' + unGrantedVisibleIds().length + ')' }}
            </button>
          }
        </div>

        <div class="picker__scroll">
          @if (isOrphanMode()) {
            @for (o of visibleOrphans(); track o.topicId) {
              <div class="topic-item topic-item--granted">
                <span class="topic-item__check topic-item__check--locked" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round">
                    <rect x="3" y="11" width="18" height="11" rx="2" ry="2" />
                    <path d="M7 11V7a5 5 0 0 1 10 0v4" />
                  </svg>
                </span>
                <div class="topic-item__body">
                  <div class="topic-item__name">{{ o.topicName }}</div>
                  <div class="topic-item__meta">
                    <span class="worker-badge" [class]="topicWorkerBadgeClass(o.topicName)">
                      {{ topicWorkerBadgeLabel(o.topicName) }}
                    </span>
                    <span class="topic-item__granted-info">Đã cấp {{ o.permission.grantedAt | dateRelative }}</span>
                  </div>
                </div>
              </div>
            } @empty {
              <div class="picker__empty-row">Không có topic mồ côi khớp filter</div>
            }
          } @else {
            @for (t of visibleTopics(); track t.topicId) {
              @let granted = t.permission !== null;
              @let checked = isSelected(t.topicId);

              <div
                class="topic-item"
                [class.topic-item--granted]="granted"
                [class.topic-item--checked]="checked"
                (click)="!granted && onToggle(t.topicId)">
                @if (granted) {
                  <span class="topic-item__check topic-item__check--locked" aria-hidden="true">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round">
                      <rect x="3" y="11" width="18" height="11" rx="2" ry="2" />
                      <path d="M7 11V7a5 5 0 0 1 10 0v4" />
                    </svg>
                  </span>
                } @else {
                  <span class="topic-item__check" [class.topic-item__check--on]="checked" aria-hidden="true">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"
                         stroke-linecap="round" stroke-linejoin="round">
                      <path d="M5 13l4 4L19 7" />
                    </svg>
                  </span>
                }

                <div class="topic-item__body">
                  <div class="topic-item__name">{{ t.topicName }}</div>

                  @if (t.serviceTasks.length > 0) {
                    <div class="topic-item__tasks">
                      Dùng bởi:
                      @for (task of t.serviceTasks; track task.elementId; let last = $last) {
                        <span class="code-inline">{{ task.elementName || task.elementId }}</span>
                        @if (!last) { <span class="task-sep">,</span> }
                      }
                    </div>
                  }

                  <div class="topic-item__meta">
                    <span class="worker-badge" [class]="topicWorkerBadgeClass(t.topicName)">
                      {{ topicWorkerBadgeLabel(t.topicName) }}
                    </span>
                    @if (granted) {
                      <span class="topic-item__granted-info">Đã cấp {{ t.permission!.grantedAt | dateRelative }}</span>
                    }
                  </div>
                </div>
              </div>
            } @empty {
              <div class="picker__empty-row">Không có topic khớp filter</div>
            }
          }
        </div>

        @if (!isOrphanMode() && canSubmit()) {
          <footer class="picker__footer">
            <span class="picker__selection-count">
              Đã chọn <strong>{{ selectedCount() }}</strong> topic
            </span>
            <button type="button" class="btn btn--primary btn--sm" (click)="submitGrant.emit()">
              Cấp {{ selectedCount() }} quyền
            </button>
          </footer>
        }
      }
    </div>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --ink-dark:      #1b355d;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --surface-hover: #f3f5f8;
      --success:       #047857;
      --danger:        #b91c1c;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
      height: 100%;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .picker {
      display: flex;
      flex-direction: column;
      height: 100%;
      background: var(--surface);
    }

    .picker__empty {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 8px;
      padding: 40px 20px;
      color: var(--muted);
      text-align: center;
    }

    .picker__empty-icon {
      display: grid;
      place-items: center;
      width: 56px;
      height: 56px;
      margin-bottom: 12px;
      border-radius: 12px;
      background: var(--surface-soft);
      color: var(--muted);
    }
    .picker__empty-icon svg { width: 24px; height: 24px; }

    .picker__empty-title {
      margin: 0;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      color: var(--ink);
    }

    .picker__empty-desc {
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
      max-width: 320px;
    }

    .picker__header {
      padding: 16px 20px;
      border-bottom: 1px solid var(--line-soft);
    }

    .picker__title {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      margin: 0 0 4px;
      font-family: var(--font-sans);
      font-size: 15px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
    }
    .picker__title svg { width: 14px; height: 14px; flex-shrink: 0; }
    .picker__title--orphan { color: var(--warning); }

    .picker__subtitle {
      margin: 0;
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;
      font-size: 12px;
      color: var(--muted);
      line-height: 1.7;
    }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    .dot-sep { color: var(--line); }

    .picker__toolbar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      padding: 10px 16px;
      background: var(--surface-soft);
      border-bottom: 1px solid var(--line-soft);
      flex-wrap: wrap;
    }

    .picker__filter-group {
      display: flex;
      align-items: center;
      gap: 4px;
      flex-wrap: wrap;
    }

    .picker__filter-label {
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      margin-right: 4px;
      line-height: 1.7;
    }

    .chip {
      display: inline-flex;
      align-items: center;
      height: 26px;
      padding: 0 10px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      white-space: nowrap;
      cursor: pointer;
      transition: all 120ms var(--easing);
    }
    .chip:hover { border-color: #a8b4c4; color: var(--ink); }
    .chip--active {
      background: var(--ink-strong);
      border-color: var(--ink-strong);
      color: #ffffff;
    }
    .chip:focus-visible {
      outline: 2px solid var(--accent-ink);
      outline-offset: 2px;
    }

    .link-action {
      display: inline-flex;
      align-items: center;
      padding: 0;
      background: transparent;
      border: 0;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--accent-ink);
      cursor: pointer;
      line-height: 1.7;
    }
    .link-action:hover { text-decoration: underline; text-underline-offset: 4px; }
    .link-action:focus-visible {
      outline: 2px solid var(--accent-ink);
      outline-offset: 3px;
      border-radius: 4px;
    }

    .picker__scroll {
      flex: 1;
      overflow-y: auto;
      padding: 8px;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    .picker__empty-row {
      padding: 24px 16px;
      text-align: center;
      color: var(--muted);
      font-size: 12px;
      line-height: 1.7;
    }

    .picker__footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      padding: 12px 20px;
      border-top: 1px solid var(--line-soft);
      background: var(--surface);
      flex-shrink: 0;
    }

    .picker__selection-count {
      font-size: 12px;
      color: var(--muted);
      line-height: 1.7;
    }
    .picker__selection-count strong {
      color: var(--ink);
      font-weight: 500;
      font-variant-numeric: tabular-nums;
    }

    /* Topic item */
    .topic-item {
      display: flex;
      align-items: flex-start;
      gap: 10px;
      padding: 10px 12px;
      background: var(--surface);
      border: 1px solid var(--line-soft);
      border-radius: 7px;
      cursor: pointer;
      transition: all 120ms var(--easing);
    }
    .topic-item:hover:not(.topic-item--granted) {
      background: var(--surface-soft);
      border-color: var(--line);
    }
    .topic-item--checked {
      background: var(--surface-hover);
      border-color: var(--ink-strong);
    }
    .topic-item--granted {
      background: var(--surface-soft);
      cursor: default;
      opacity: 0.85;
    }

    .topic-item__check {
      display: grid;
      place-items: center;
      width: 18px;
      height: 18px;
      flex-shrink: 0;
      margin-top: 1px;
      border: 1.5px solid #a8b4c4;
      border-radius: 4px;
      background: var(--surface);
      color: #ffffff;
      transition: all 120ms var(--easing);
    }
    .topic-item__check svg {
      width: 12px;
      height: 12px;
      opacity: 0;
      transform: scale(0.7);
      transition: opacity 100ms var(--easing), transform 100ms var(--easing);
    }
    .topic-item__check--on {
      background: var(--ink-strong);
      border-color: var(--ink-strong);
    }
    .topic-item__check--on svg {
      opacity: 1;
      transform: scale(1);
    }
    .topic-item__check--locked {
      border: 0;
      background: transparent;
      color: var(--muted);
    }
    .topic-item__check--locked svg {
      width: 14px;
      height: 14px;
      opacity: 1;
      transform: none;
    }

    .topic-item__body {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    .topic-item__name {
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
      word-break: break-word;
      font-variant-numeric: tabular-nums;
    }

    .topic-item__tasks {
      display: flex;
      align-items: center;
      gap: 4px;
      flex-wrap: wrap;
      font-size: 11px;
      color: var(--muted);
      line-height: 1.7;
    }
    .task-sep { color: var(--line); }

    .topic-item__meta {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }

    .topic-item__granted-info {
      font-size: 11px;
      color: var(--muted);
      font-style: italic;
      line-height: 1.7;
    }

    /* Worker badge — dot + text */
    .worker-badge {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      padding: 0;
      background: transparent;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      color: var(--muted);
    }
    .worker-badge::before {
      content: '';
      display: inline-block;
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .worker-badge--online  { color: var(--success); }
    .worker-badge--offline { color: var(--danger); }
    .worker-badge--unknown { color: var(--muted); }

    /* Buttons */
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
      transition: all 150ms var(--easing);
    }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--primary {
      background: var(--ink-strong);
      color: #ffffff;
    }
    .btn--primary:hover:not(:disabled) { background: var(--ink-dark); }
  `],
})
export class TopicGrantPickerComponent {
  protected readonly workerStatus = inject(WorkerStatusStore);

  readonly process = input<ProcessGroup | null>(null);
  readonly orphans = input<OrphanGroup[]>([]);
  readonly selectedProcessId = input<string | null>(null);
  readonly selectedTopicIds = input<readonly string[]>([]);
  readonly workerFilter = input<GroupedPermissionWorkerFilter>('all');
  readonly serviceId = input.required<string>();

  readonly toggleTopic = output<string>();
  readonly selectAll = output<string[]>();
  readonly clearSelection = output<void>();
  readonly changeWorkerFilter = output<GroupedPermissionWorkerFilter>();
  readonly submitGrant = output<void>();

  protected readonly ORPHAN_PROCESS_ID = ORPHAN_PROCESS_ID;

  protected readonly isOrphanMode = computed(
    () => this.selectedProcessId() === ORPHAN_PROCESS_ID,
  );

  protected readonly visibleTopics = computed<TopicItem[]>(() => {
    const p = this.process();
    if (!p) return [];
    const filter = this.workerFilter();
    if (filter === 'all') return p.topics;
    if (filter === 'has') return p.topics.filter((t) => (t.workerCount ?? 0) > 0);
    if (filter === 'no') return p.topics.filter((t) => t.workerCount === 0);
    return p.topics;
  });

  protected readonly visibleOrphans = computed<OrphanGroup[]>(() => {
    if (!this.isOrphanMode()) return [];
    const filter = this.workerFilter();
    if (filter === 'all') return this.orphans();
    if (filter === 'has') return this.orphans().filter((o) => (o.workerCount ?? 0) > 0);
    if (filter === 'no') return this.orphans().filter((o) => o.workerCount === 0);
    return this.orphans();
  });

  protected readonly unGrantedVisibleIds = computed<string[]>(() =>
    this.visibleTopics()
      .filter((t) => t.permission === null)
      .map((t) => t.topicId),
  );

  protected readonly selectedCount = computed(() => this.selectedTopicIds().length);

  protected readonly canSubmit = computed(() => this.selectedCount() > 0);

  protected readonly allVisibleSelected = computed(() => {
    const visible = this.unGrantedVisibleIds();
    if (visible.length === 0) return false;
    const sel = new Set(this.selectedTopicIds());
    return visible.every((id) => sel.has(id));
  });

  protected isSelected(topicId: string): boolean {
    return this.selectedTopicIds().includes(topicId);
  }

  protected onToggle(topicId: string): void {
    this.toggleTopic.emit(topicId);
  }

  protected onToggleAll(): void {
    if (this.allVisibleSelected()) {
      this.clearSelection.emit();
    } else {
      this.selectAll.emit(this.unGrantedVisibleIds());
    }
  }

  protected onFilterChange(filter: GroupedPermissionWorkerFilter): void {
    this.changeWorkerFilter.emit(filter);
  }

  protected topicWorkerCount(topicName: string): number {
    return this.workerStatus.workerCountForTopic(this.serviceId(), topicName);
  }

  protected topicWorkerBadgeClass(topicName: string): string {
    const count = this.topicWorkerCount(topicName);
    if (count === 0) return 'worker-badge--offline';
    return 'worker-badge--online';
  }

  protected topicWorkerBadgeLabel(topicName: string): string {
    const count = this.topicWorkerCount(topicName);
    return count === 0 ? 'Không có worker' : `${count} worker`;
  }
}