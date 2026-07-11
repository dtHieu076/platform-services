import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { BackgroundJobResponse } from '../../../../core/api';

export const BackgroundJobProgressActions = createActionGroup({
    source: 'BackgroundJobProgress',
    events: {
        'Start Polling': props<{ jobId: string }>(),
        'Poll Tick Success': props<{ response: BackgroundJobResponse }>(),
        'Poll Tick Failure': props<{ error: any }>(),
        'Cancel Job': props<{ jobId: string }>(),
        'Cancel Job Success': emptyProps(),
        'Cancel Job Failure': props<{ error: any }>(),
        'Stop Polling': emptyProps(),
        'Reset': emptyProps()
    }
});