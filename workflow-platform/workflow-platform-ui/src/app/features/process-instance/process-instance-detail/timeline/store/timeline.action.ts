import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ApplicationError } from '../../../../../core/http/http-error.util';
import { TimelineFilterCategory } from '../types/timeline.interface';
import { ProcessInstanceTimelineResponse } from '../../../models';

export const TimelineActions = createActionGroup({
  source: 'ProcessInstanceTimeline',
  events: {
    'Load Timeline': props<{
      instanceId: string;
      from?: string;
      to?: string;
      eventTypes?: string[];
      pageSize?: number;
    }>(),
    'Load Timeline Success': props<{ response: ProcessInstanceTimelineResponse }>(),
    'Load Timeline Failure': props<{ error: ApplicationError }>(),

    'Load More': emptyProps(),
    'Load More Success': props<{ response: ProcessInstanceTimelineResponse }>(),
    'Load More Failure': props<{ error: ApplicationError }>(),

    'Toggle Event Expand': props<{ eventId: string }>(),
    'Set Filter Category': props<{ category: TimelineFilterCategory }>(),
    'Set Only Errors': props<{ value: boolean }>(),
    'Set Search Query': props<{ query: string }>(),

    Reset: emptyProps(),
  },
});
