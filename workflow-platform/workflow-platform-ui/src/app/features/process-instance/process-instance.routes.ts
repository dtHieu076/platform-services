import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { ProcessInstanceDetailEffects } from './process-instance-detail/store/process-instance-detail.effect';
import { processInstanceDetailReducer } from './process-instance-detail/store/process-instance-detail.reducer';
import { ProcessInstanceHistoryEffects } from './process-instance-history/store/process-instance-history.effect';
import { processInstanceHistoryReducer } from './process-instance-history/store/process-instance-history.reducer';
import { ProcessInstanceListEffects } from './process-instance-list/store/process-instance-list.effect';
import { processInstanceListReducer } from './process-instance-list/store/process-instance-list.reducer';
import { timelineReducer } from './process-instance-detail/timeline/store/timeline.reducer';
import { TimelineEffects } from './process-instance-detail/timeline/store/timeline.effect';

export const routes: Routes = [
  {
    path: '',
    providers: [
      provideState('processInstanceList', processInstanceListReducer),
      provideState('processInstanceDetail', processInstanceDetailReducer),
      provideState('processInstanceHistory', processInstanceHistoryReducer),
      provideState('processInstanceTimeline', timelineReducer),
      provideEffects(
        ProcessInstanceListEffects,
        ProcessInstanceDetailEffects,
        ProcessInstanceHistoryEffects,
        TimelineEffects,
      ),
    ],
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./process-instance-list/component/process-instance-list.component').then(
            (m) => m.ProcessInstanceListComponent,
          ),
      },
      {
        path: ':id/history',
        loadComponent: () =>
          import('./process-instance-history/component/process-instance-history.component').then(
            (m) => m.ProcessInstanceHistoryComponent,
          ),
      },
      {
        path: ':id',
        loadComponent: () =>
          import('./process-instance-detail/component/process-instance-detail.component').then(
            (m) => m.ProcessInstanceDetailComponent,
          ),
      },
    ],
  },
];
