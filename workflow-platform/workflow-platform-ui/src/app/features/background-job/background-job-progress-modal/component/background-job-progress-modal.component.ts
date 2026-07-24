import { Component, OnInit, OnDestroy, inject, input, output, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { BackgroundJobProgressActions } from '../store/background-job-progress.action';
import { BackgroundJobProgressState } from '../types/background-job-progress.state';

@Component({
    selector: 'app-background-job-progress-modal',
    standalone: true,
    imports: [CommonModule],
    templateUrl: './background-job-progress-modal.component.html',
    styleUrl: './background-job-progress-modal.component.scss'
})
export class BackgroundJobProgressModalComponent implements OnInit, OnDestroy {
    private readonly store = inject(Store);
    readonly jobId = input.required<string>();
    readonly close = output<void>();

    private readonly state = this.store.selectSignal((s: any) => s.backgroundJobProgress as BackgroundJobProgressState);

    protected readonly job = computed(() => this.state()?.job);
    protected readonly pollingStatus = computed(() => this.state()?.pollingStatus ?? 'idle');
    protected readonly cancelStatus = computed(() => this.state()?.cancelStatus ?? 'idle');
    protected readonly pollError = computed(() => this.state()?.pollError);

    protected readonly progressPercent = computed(() => {
        const j = this.job();
        if (!j) return 0;
        if (j.status === 'completed') return 100;
        if (j.status === 'failed' || j.status === 'cancelled') return 100;
        if (j.progress != null) return Math.round(j.progress);

        const total = j.matchedCount ?? 0;
        if (total === 0) return 0;
        const processed = (j.affectedCount ?? 0) + (j.failedCount ?? 0);
        return Math.min(100, Math.round((processed / total) * 100));
    });

    protected readonly canCancel = computed(() =>
        this.job()?.status === 'queued' && this.cancelStatus() !== 'loading'
    );

    protected readonly statusLabel = computed(() => {
        const s = this.job()?.status;
        return ({
            queued: 'Đang xếp hàng',
            running: 'Đang xử lý',
            completed: 'Hoàn thành',
            failed: 'Thất bại',
            cancelled: 'Đã hủy'
        } as Record<string, string>)[s || ''] || s || '—';
    });

    ngOnInit(): void {
        this.store.dispatch(BackgroundJobProgressActions.startPolling({ jobId: this.jobId() }));
    }

    ngOnDestroy(): void {
        this.store.dispatch(BackgroundJobProgressActions.reset());
    }

    protected onCancel(): void {
        this.store.dispatch(BackgroundJobProgressActions.cancelJob({ jobId: this.jobId() }));
    }

    protected onClose(): void {
        this.close.emit();
    }
}