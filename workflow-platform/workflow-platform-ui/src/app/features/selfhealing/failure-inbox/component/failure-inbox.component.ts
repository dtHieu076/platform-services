import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { FailureFiltersComponent } from './failure-filters.component';
import { FailureGroupCardComponent } from './failure-group-card.component';
import { FailureInboxActions } from '../store/failure-inbox.action';
import { selectFailureInboxState } from '../store/failure-inbox.reducer';
import type { FailureInboxState } from '../types/failure-inbox.state';
import type { FailureListFilter } from '../../models';
import { SelfhealingRealtimeStore } from '../../selfhealing-realtime.store';

@Component({
  selector: 'app-failure-inbox',
  standalone: true,
  imports: [TranslatePipe, FailureFiltersComponent, FailureGroupCardComponent],
  templateUrl: './failure-inbox.component.html',
  styleUrl: './failure-inbox.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FailureInboxComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ failureInbox: FailureInboxState }>);
  private readonly state = this.store.selectSignal(selectFailureInboxState);
  private readonly realtimeStore = inject(SelfhealingRealtimeStore);

  protected readonly items = computed(() => this.state()?.items ?? []);
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.error);
  protected readonly pagination = computed(() => this.state()?.pagination);
  protected readonly filter = computed<FailureListFilter>(
    () => this.state()?.filter ?? { page: 1, pageSize: 20, sortBy: 'detectedAt', sortDir: 'desc' },
  );

  ngOnInit(): void {
    this.store.dispatch(FailureInboxActions.loadList({}));
    this.realtimeStore.startForInbox();
  }

  ngOnDestroy(): void {
    this.realtimeStore.stop();
    this.store.dispatch(FailureInboxActions.reset());
  }

  protected onFilterChange(patch: Partial<FailureListFilter>): void {
    this.store.dispatch(FailureInboxActions.changeFilter({ patch }));
  }

  protected onRefresh(): void {
    this.store.dispatch(FailureInboxActions.refresh());
  }

  protected onPageChange(page: number): void {
    const p = this.pagination();
    if (!p) return;
    const totalPages = p.totalPages ?? 1;
    if (page < 1 || page > totalPages) return;
    this.store.dispatch(FailureInboxActions.changeFilter({ patch: { page } }));
  }
}
