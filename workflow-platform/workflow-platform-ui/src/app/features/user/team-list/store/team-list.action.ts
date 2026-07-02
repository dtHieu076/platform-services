import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  TeamResponse,
  PageResponseTeamResponse,
} from '../../../../core/api';

export interface TeamListFilter {
  page?: number;
  pageSize?: number;
  search?: string;
}

export const TeamListActions = createActionGroup({
  source: 'TeamList',
  events: {
    'Load List': props<{ filter: TeamListFilter }>(),
    'Load List Success': props<{ response: PageResponseTeamResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Create Team': props<{ request: any }>(),
    'Create Team Success': props<{ response: TeamResponse }>(),
    'Create Team Failure': props<{ error: any }>(),
    'Update Team': props<{ id: string; request: any }>(),
    'Update Team Success': props<{ response: TeamResponse }>(),
    'Update Team Failure': props<{ error: any }>(),
    'Delete Team': props<{ id: string }>(),
    'Delete Team Success': props<{ id: string }>(),
    'Delete Team Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
