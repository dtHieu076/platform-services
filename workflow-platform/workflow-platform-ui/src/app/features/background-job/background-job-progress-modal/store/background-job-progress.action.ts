import { ApplicationError } from '../../../../core/http/http-error.util';
import { createActionGroup, emptyProps, props } from '@ngrx/store'; import { BackgroundJobResponse } from '../../models/index';

export const BackgroundJobProgressActions = createActionGroup({
    source: 'BackgroundJobProgress',
    events: {
        'Start Polling': props<{ jobId: string }>(),
        'Poll Tick Success': props<{ response: BackgroundJobResponse }>(),
        'Poll Tick Failure': props<{ error: ApplicationError }>(),
        'Cancel Job': props<{ jobId: string }>(),
        'Cancel Job Success': emptyProps(),
        'Cancel Job Failure': props<{ error: ApplicationError }>(),
        'Stop Polling': emptyProps(),
        'Reset': emptyProps()
    }
});
