import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessDefinitionDetailResponse } from '../../../../core/api';

export const ProcessDefinitionDetailActions = createActionGroup({
  source: 'ProcessDefinitionDetail',
  events: {
    'Load Detail': props<{ id: string; includeBpmn?: boolean; includeVersions?: boolean }>(),
    'Load Detail Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
