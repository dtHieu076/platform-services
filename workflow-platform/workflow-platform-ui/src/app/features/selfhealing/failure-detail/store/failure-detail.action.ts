import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { DryRunResult, FailureDetail } from '../../models';

export const FailureDetailActions = createActionGroup({
  source: 'FailureDetail',
  events: {
    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ detail: FailureDetail }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),
    Refresh: emptyProps(),

    'Open Approve Modal': props<{ actionId: string }>(),
    'Close Approve Modal': emptyProps(),
    'Approve Action': props<{ failureId: string; actionId: string }>(),
    'Approve Action Success': props<{ detail: FailureDetail }>(),
    'Approve Action Failure': props<{ error: ApplicationError }>(),

    'Open Reject Modal': props<{ actionId: string }>(),
    'Close Reject Modal': emptyProps(),
    'Reject Action': props<{ failureId: string; actionId: string; reason: string }>(),
    'Reject Action Success': props<{ detail: FailureDetail }>(),
    'Reject Action Failure': props<{ error: ApplicationError }>(),

    'Approve Agent Run': props<{ failureId: string; runId: string }>(),
    'Approve Agent Run Success': emptyProps(),
    'Approve Agent Run Failure': props<{ error: ApplicationError }>(),

    'Reject Agent Run': props<{ failureId: string; runId: string; reason?: string }>(),
    'Reject Agent Run Success': emptyProps(),
    'Reject Agent Run Failure': props<{ error: ApplicationError }>(),

    'Open Escalate Modal': emptyProps(),
    'Close Escalate Modal': emptyProps(),
    Escalate: props<{ failureId: string; reason: string; assignee?: string }>(),
    'Escalate Success': props<{ detail: FailureDetail }>(),
    'Escalate Failure': props<{ error: ApplicationError }>(),

    'Open Dry Run Modal': props<{ actionId: string }>(),
    'Close Dry Run Modal': emptyProps(),
    'Run Dry Run': props<{ failureId: string; actionId: string }>(),
    'Run Dry Run Success': props<{ result: DryRunResult }>(),
    'Run Dry Run Failure': props<{ error: ApplicationError }>(),

    'Verify Now': props<{ failureId: string }>(),
    'Verify Now Success': props<{ detail: FailureDetail }>(),
    'Verify Now Failure': props<{ error: ApplicationError }>(),

    'Open Evidence Viewer': props<{ evidenceId: string }>(),
    'Close Evidence Viewer': emptyProps(),

    Reset: emptyProps(),
  },
});
