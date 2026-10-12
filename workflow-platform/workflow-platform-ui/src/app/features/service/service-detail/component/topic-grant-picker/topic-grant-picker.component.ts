import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import {
  GroupedPermissionWorkerFilter,
  GroupedTopicPermissionsResponse,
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
  templateUrl: './topic-grant-picker.component.html',
  styleUrl: './topic-grant-picker.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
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

  protected readonly isOrphanMode = computed(() => this.selectedProcessId() === ORPHAN_PROCESS_ID);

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

  protected onWorkerBadgeClass(count: number | null): string {
    if (count === null) return 'worker-badge--unknown';
    if (count === 0) return 'worker-badge--offline';
    return 'worker-badge--online';
  }

  protected onWorkerBadgeLabel(count: number | null): string {
    if (count === null) return 'Chưa xác định';
    if (count === 0) return 'Không có worker';
    return `${count} worker`;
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
