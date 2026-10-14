import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ProcessInstanceDetailResponse } from '../../../models';

export interface HeroProgressStep {
  readonly elementId: string;
  readonly elementName: string;
  readonly state: 'pending' | 'running' | 'completed' | 'terminated';
}

@Component({
  selector: 'app-instance-hero',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './instance-hero.component.html',
  styleUrl: './instance-hero.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class InstanceHeroComponent {
  readonly detail = input.required<ProcessInstanceDetailResponse>();
  readonly steps = input.required<readonly HeroProgressStep[]>();
  readonly canSuspend = input<boolean>(false);
  readonly canResume = input<boolean>(false);
  readonly canTerminate = input<boolean>(false);
  readonly canOverride = input<boolean>(false);
  readonly actionBusy = input<boolean>(false);

  readonly stepClick = output<string>();
  readonly refresh = output<void>();
  readonly suspend = output<void>();
  readonly resume = output<void>();
  readonly terminate = output<void>();
  readonly openVariableModal = output<void>();

  // ==== Computed ====

  protected readonly completedCount = computed(() => this.steps().filter((s) => s.state === 'completed').length);

  protected readonly totalCount = computed(() => this.steps().length);

  protected readonly runningStep = computed(() => this.steps().find((s) => s.state === 'running') ?? null);

  protected readonly statusVariant = computed(() => {
    const s = this.detail().status ?? '';
    if (s === 'running') return 'active';
    if (s === 'suspended') return 'warning';
    if (s === 'completed') return 'info';
    if (s === 'terminated' || s === 'incident') return 'danger';
    return 'neutral';
  });

  protected readonly statusLabel = computed(() => {
    const s = this.detail().status ?? '';
    const map: Record<string, string> = {
      running: 'Đang chạy',
      suspended: 'Tạm dừng',
      completed: 'Hoàn tất',
      terminated: 'Đã hủy',
      incident: 'Sự cố',
    };
    return map[s] ?? s;
  });

  protected readonly elapsedLabel = computed(() => {
    const start = this.detail().startTime;
    const end = this.detail().endTime;
    if (!start) return '—';
    const startMs = new Date(start).getTime();
    const endMs = end ? new Date(end).getTime() : Date.now();
    const diffMs = endMs - startMs;
    if (diffMs < 1000) return '< 1 giây';
    if (diffMs < 60_000) return `${Math.floor(diffMs / 1000)} giây`;
    if (diffMs < 3_600_000) return `${Math.floor(diffMs / 60_000)} phút`;
    const hours = Math.floor(diffMs / 3_600_000);
    const mins = Math.floor((diffMs % 3_600_000) / 60_000);
    return `${hours}h ${mins}m`;
  });

  protected readonly progressPct = computed(() => {
    const total = this.totalCount();
    if (total === 0) return 0;
    return Math.round((this.completedCount() / total) * 100);
  });

  protected onStepClick(elementId: string): void {
    this.stepClick.emit(elementId);
  }
}
