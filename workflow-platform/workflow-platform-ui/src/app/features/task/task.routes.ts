import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.task.list',
      icon: 'tasks',
    },
    loadComponent: () => import('../task/task-list/component/task-list.component').then((m) => m.TaskList),
  },
];
