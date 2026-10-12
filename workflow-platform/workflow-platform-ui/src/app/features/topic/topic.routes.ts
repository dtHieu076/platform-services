import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.topic.list',
      icon: 'topics',
    },
    loadComponent: () => import('./topic-list/component/topic-list.component').then((m) => m.TopicListComponent),
  },
];
