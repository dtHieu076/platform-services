import { selectTaskListState } from '../store/task-list.reducer';

import { Component, OnInit, OnDestroy, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TaskListActions, TaskListView } from '../store/task-list.action';
@Component({
    selector: 'app-task-list',
    standalone: true,
    imports: [CommonModule, FormsModule],
    templateUrl: './task-list.component.html',
    styleUrl: './task-list.component.scss'
})
export class TaskList implements OnInit, OnDestroy {
    private readonly store = inject(Store);

    private readonly state = this.store.selectSignal(selectTaskListState);
    protected readonly items = computed(() => this.state()?.items || []);
    protected readonly status = computed(() => this.state()?.status || 'idle');
    protected readonly pagination = computed(() => this.state()?.pagination || null);
    protected readonly filter = computed(() => this.state()?.filter || {});
    protected readonly view = computed<TaskListView>(() => this.state()?.view || 'active');
    protected readonly detail = computed(() => this.state()?.detail || null);
    protected readonly detailStatus = computed(() => this.state()?.detailStatus || 'idle');
    protected readonly detailError = computed(() => this.state()?.detailError || null);

    protected topicSearch = signal('');
    protected showDetailModal = signal(false);

    ngOnInit(): void { this.load(); }

    ngOnDestroy(): void {
        this.store.dispatch(TaskListActions.reset());
    }

    protected load(): void {
        this.store.dispatch(TaskListActions.loadList({
            filter: {
                page: this.filter().page ?? 1,
                pageSize: this.filter().pageSize ?? 20,
                status: this.filter().status,
                topicName: this.topicSearch() || undefined,
                sortBy: 'createdAt',
                sortDir: 'desc'
            }
        }));
    }

    protected onSetView(view: TaskListView): void {
        this.store.dispatch(TaskListActions.setView({ view }));
        this.load();
    }

    protected onSearch(): void {
        this.store.dispatch(TaskListActions.setFilter({ filter: { topicName: this.topicSearch() || undefined, page: 1 } }));
        this.load();
    }

    protected onPageChange(page: number): void {
        this.store.dispatch(TaskListActions.setPage({ page }));
        this.load();
    }

    protected onRefresh(): void {
        this.store.dispatch(TaskListActions.refresh());
    }

    protected onViewDetail(id: string): void {
        this.showDetailModal.set(true);
        this.store.dispatch(TaskListActions.loadJobDetail({ id }));
    }

    protected closeDetailModal(): void {
        this.showDetailModal.set(false);
        this.store.dispatch(TaskListActions.clearJobDetail());
    }

    protected getStatusBadgeClass(status?: string): string {
        switch (status) {
            case 'pending': return 'badge-info';
            case 'locked': return 'badge-warning';
            case 'completed': return 'badge-success';
            case 'failed': return 'badge-danger';
            default: return 'badge-neutral';
        }
    }
}
