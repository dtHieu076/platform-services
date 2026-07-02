import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessInstanceHistoryResponse } from '../../../../core/api';

export const ProcessInstanceHistoryActions = createActionGroup({
  source: 'ProcessInstanceHistory',
  events: {
    'Load History': props<{ id: string }>(),
    'Load History Success': props<{ response: ProcessInstanceHistoryResponse }>(),
    'Load History Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
