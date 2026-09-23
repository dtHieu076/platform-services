import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { EnvironmentResponse, CreateEnvironmentRequest } from '../models';
export const EnvironmentActions = createActionGroup({
  source: 'Environment',
  events: {
    'Load List': emptyProps(),
    'Load List Success': props<{ response: EnvironmentResponse[] }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),
    'Create Environment': props<{ request: CreateEnvironmentRequest }>(),
    'Create Environment Success': props<{ response: EnvironmentResponse }>(),
    'Create Environment Failure': props<{ error: ApplicationError }>(),
    'Reset': emptyProps(),
  },
});
