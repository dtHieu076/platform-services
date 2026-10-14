import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { OpenIncidentItem } from '../../../models';
import { ProcessInstanceDetailActions } from '../../store/process-instance-detail.action';
import { ProcessInstanceDetailState } from '../../types/process-instance-detail.state';

@Component({
  selector: 'app-problems-tab',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './problems-tab.component.html',
  styleUrl: './problems-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProblemsTabComponent {
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);

  readonly openIncidents = input<readonly OpenIncidentItem[]>([]);
  readonly failedJobs = input<readonly any[]>([]);
  readonly adminActions = input<readonly any[]>([]);

  private readonly state = this.store.selectSignal((s) => s.processInstanceDetail);

  protected readonly realtimeIncidents = computed(() => this.state()?.realtime?.recentIncidents ?? []);

  protected readonly hasAnyProblem = computed(
    () =>
      this.openIncidents().length > 0 ||
      this.failedJobs().length > 0 ||
      this.adminActions().length > 0 ||
      this.realtimeIncidents().length > 0,
  );

  protected onViewOnDiagram(elementId: string | undefined | null): void {
    if (!elementId) return;
    this.store.dispatch(ProcessInstanceDetailActions.selectDiagramElement({ elementId }));
    this.store.dispatch(ProcessInstanceDetailActions.setActiveTab({ tab: 'story' }));
  }
}
