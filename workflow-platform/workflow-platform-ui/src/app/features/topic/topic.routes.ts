import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./topic-list/component/topic-list.component').then(m => m.TopicListComponent)
  }
];

