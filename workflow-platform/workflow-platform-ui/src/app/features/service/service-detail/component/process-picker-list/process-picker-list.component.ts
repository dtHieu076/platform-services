import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ProcessGroup } from '../../../models';

export const ORPHAN_PROCESS_ID = '__orphan__';

export type ProcessParticipationFilter = 'all' | 'joined' | 'not-joined';

@Component({
  selector: 'app-process-picker-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './process-picker-list.component.html',
  styleUrl: './process-picker-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProcessPickerListComponent {
  readonly processes = input.required<ProcessGroup[]>();
  readonly orphans = input.required<any[]>();
  readonly selectedProcessId = input<string | null>(null);

  readonly processSelected = output<string>();

  protected readonly ORPHAN_PROCESS_ID = ORPHAN_PROCESS_ID;
  protected readonly searchTerm = signal('');
  protected readonly participationFilter = signal<ProcessParticipationFilter>('all');

  protected readonly joinedCount = computed(() => this.processes().filter((p) => p.grantedTopics > 0).length);

  protected readonly notJoinedCount = computed(() => this.processes().filter((p) => p.grantedTopics === 0).length);

  protected readonly filteredProcesses = computed(() => {
    let list = this.processes();

    // Filter theo trạng thái tham gia
    const pf = this.participationFilter();
    if (pf === 'joined') {
      list = list.filter((p) => p.grantedTopics > 0);
    } else if (pf === 'not-joined') {
      list = list.filter((p) => p.grantedTopics === 0);
    }

    // Filter theo search (process name hoặc process key)
    const term = this.searchTerm().trim().toLowerCase();
    if (term) {
      list = list.filter(
        (p) => p.processName.toLowerCase().includes(term) || p.processKey.toLowerCase().includes(term),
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
