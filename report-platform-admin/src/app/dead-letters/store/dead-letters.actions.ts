import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DeadLetterRecord } from '../../shared/types/dead-letter.model';

export const DeadLettersActions = createActionGroup({
  source: 'Dead Letters',
  events: {
    'Load Records': emptyProps(),
    'Load Records Success': props<{ records: DeadLetterRecord[] }>(),
    'Load Records Failure': props<{ error: string }>(),
    'Retry Record': props<{ id: string }>(),
    'Retry Record Success': props<{ id: string }>(),
    'Retry Record Failure': props<{ error: string }>(),
    'Discard Record': props<{ id: string; reason: string }>(),
    'Discard Record Success': props<{ id: string }>(),
    'Discard Record Failure': props<{ error: string }>()
  }
});
