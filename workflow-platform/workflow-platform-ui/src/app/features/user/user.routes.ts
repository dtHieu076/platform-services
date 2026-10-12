import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { TeamListEffects } from './team/store/team-list.effect';
import { TEAM_LIST_FEATURE_KEY, teamListReducer } from './team/store/team-list.reducer';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    data: {
      title: 'menu.user.list',
      icon: 'users',
    },
    loadComponent: () => import('./user-list/component/user-list.component').then((m) => m.UserListComponent),
  },
  {
    path: 'teams',
    data: {
      title: 'menu.user.teamList',
      icon: 'users',
    },
    providers: [provideState(TEAM_LIST_FEATURE_KEY, teamListReducer), provideEffects(TeamListEffects)],
    loadComponent: () => import('./team/component/team-list.component').then((m) => m.TeamListComponent),
  },
];
