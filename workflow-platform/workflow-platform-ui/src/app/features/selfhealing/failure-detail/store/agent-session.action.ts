import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { AgentSession } from '../../models';

export const AgentSessionActions = createActionGroup({
  source: 'AgentSession',
  events: {
    'Load Sessions': props<{ failureId: string }>(),
    'Load Sessions Success': props<{ sessions: AgentSession[] }>(),
    'Load Sessions Failure': props<{ error: ApplicationError }>(),

    'Select Session': props<{ sessionId: string }>(),

    'Load Detail': props<{ sessionId: string }>(),
    'Load Detail Success': props<{ session: AgentSession }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),

    'Start Investigation': props<{ failureId: string }>(),
    'Start Investigation Success': props<{ session: AgentSession }>(),
    'Start Investigation Failure': props<{ error: ApplicationError }>(),

    'Cancel Session': props<{ sessionId: string; reason?: string }>(),
    'Cancel Session Success': props<{ sessionId: string }>(),
    'Cancel Session Failure': props<{ error: ApplicationError }>(),

    'Answer Question': props<{ sessionId: string; answer: string }>(),
    'Answer Question Success': props<{ session: AgentSession }>(),
    'Answer Question Failure': props<{ error: ApplicationError }>(),

    'Load Report': props<{ sessionId: string }>(),
    'Load Report Success': props<{ report: import('../../models').AgentReportView }>(),
    'Load Report Failure': props<{ error: ApplicationError }>(),

    'Resume Session': props<{ sessionId: string }>(),
    'Resume Session Success': props<{ session: AgentSession }>(),
    'Resume Session Failure': props<{ error: ApplicationError }>(),

    Reset: emptyProps(),
  },
});
