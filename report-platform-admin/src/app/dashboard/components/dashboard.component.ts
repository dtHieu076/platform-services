import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { DashboardActions } from '../store/dashboard.actions';
import { dashboardFeature } from '../store/dashboard.reducer';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, TranslocoModule],
  templateUrl: './dashboard.component.html'
})
export class DashboardComponent implements OnInit {
  private store = inject(Store);

  stats$ = this.store.select(dashboardFeature.selectStats);
  recentJobs$ = this.store.select(dashboardFeature.selectRecentJobs);
  status$ = this.store.select(dashboardFeature.selectStatus);
  error$ = this.store.select(dashboardFeature.selectError);

  ngOnInit(): void {
    this.store.dispatch(DashboardActions.loadStats());
  }
}

