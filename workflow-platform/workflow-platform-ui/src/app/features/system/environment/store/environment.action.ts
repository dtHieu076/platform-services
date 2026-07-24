import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { EnvironmentResponse } from '../../../../core/api';

export const EnvironmentActions = createActionGroup({
  source: 'Environment',
  events: {
    'Load List': emptyProps(),
    'Load List Success': props<{ response: EnvironmentResponse[] }>(),
    'Load List Failure': props<{ error: any }>(),
    'Create Environment': props<{ request: any }>(),
    'Create Environment Success': props<{ response: EnvironmentResponse }>(),
    'Create Environment Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
