import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { JobsActions } from '../store/jobs.actions';
import { jobsFeature } from '../store/jobs.reducer';

@Component({
  selector: 'app-jobs',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './jobs.component.html'
})
export class JobsComponent implements OnInit {
  private store = inject(Store);

  jobs$ = this.store.select(jobsFeature.selectJobs);
  status$ = this.store.select(jobsFeature.selectStatus);
  error$ = this.store.select(jobsFeature.selectError);

  // Local Reactive Filters State Signals
  selectedTenant = signal('');
  selectedStatus = signal('');
  searchCode = signal('');

  // Computed selector running locally in memory
  filteredJobs = computed(() => {
    let list: any[] = [];
    this.jobs$.subscribe(j => list = j).unsubscribe();

    const tenant = this.selectedTenant();
    const status = this.selectedStatus();
    const code = this.searchCode().toUpperCase().trim();

    return list.filter(job => {
      return (!tenant || job.tenantCode === tenant) &&
             (!status || job.status === status) &&
             (!code || (job.reportCode && job.reportCode.toUpperCase().includes(code)));
    });
  });

  ngOnInit(): void {
    this.store.dispatch(JobsActions.loadJobs());
  }

  onForceCancel(jobId: string): void {
    this.store.dispatch(JobsActions.forceCancelJob({ jobId, reason: 'Operator manual force cancellation' }));
  }
}

