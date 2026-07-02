import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessInstanceDetailResponse } from '../../../../core/api';

export const ProcessInstanceDetailActions = createActionGroup({
  source: 'ProcessInstanceDetail',
  events: {
    'Load Detail': props<{ id: string; includeVariables?: boolean; includeActiveElements?: boolean }>(),
    'Load Detail Success': props<{ response: ProcessInstanceDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Terminate': props<{ id: string; reason: string; notifyActiveWorkers?: boolean }>(),
    'Terminate Success': props<{ response: any }>(),
    'Terminate Failure': props<{ error: any }>(),
    'Suspend': props<{ id: string }>(),
    'Suspend Success': props<{ response: any }>(),
    'Suspend Failure': props<{ error: any }>(),
    'Resume': props<{ id: string }>(),
    'Resume Success': props<{ response: any }>(),
    'Resume Failure': props<{ error: any }>(),
    'Update Variable': props<{ id: string; variableName: string; newValue: any; scopeElementInstanceKey?: number; reason: string; confirm: boolean }>(),
    'Update Variable Success': props<{ response: any }>(),
    'Update Variable Failure': props<{ error: any }>(),
    'Move Token': props<{ id: string; fromElementInstanceKey: number; fromElementId: string; toElementId: string; cancelCurrentToken?: boolean; reason: string; confirm: boolean }>(),
    'Move Token Success': props<{ response: any }>(),
    'Move Token Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
