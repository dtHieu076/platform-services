import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type {
  EvaluationReport,
  AnalyticsOverview,
  AutoFixRatePoint,
  LlmUsagePoint,
  MttrPoint,
  SilentErrorPoint,
  WrongActionItem,
} from '../../models';
import type { AnalyticsGranularity, AnalyticsPreset, AnalyticsRange } from '../types/selfhealing-analytics.state';

export const SelfhealingAnalyticsActions = createActionGroup({
  source: 'SelfhealingAnalytics',
  events: {
    'Load Dashboard': emptyProps(),

    'Set Preset': props<{ preset: AnalyticsPreset }>(),
    'Set Range': props<{ range: AnalyticsRange }>(),
    'Set Granularity': props<{ granularity: AnalyticsGranularity }>(),
    Refresh: emptyProps(),

    'Load Overview Success': props<{ overview: AnalyticsOverview }>(),
    'Load Overview Failure': props<{ error: ApplicationError }>(),

    'Load Mttr Success': props<{ points: MttrPoint[] }>(),
    'Load Mttr Failure': props<{ error: ApplicationError }>(),

    'Load AutoFix Success': props<{ points: AutoFixRatePoint[] }>(),
    'Load AutoFix Failure': props<{ error: ApplicationError }>(),

    'Load LlmUsage Success': props<{ points: LlmUsagePoint[] }>(),
    'Load LlmUsage Failure': props<{ error: ApplicationError }>(),

    'Load WrongActions Success': props<{ items: WrongActionItem[] }>(),
    'Load WrongActions Failure': props<{ error: ApplicationError }>(),

    'Load SilentErrors Success': props<{ points: SilentErrorPoint[] }>(),
    'Load SilentErrors Failure': props<{ error: ApplicationError }>(),

    'Load Roi': emptyProps(),
    'Load Roi Success': props<{ roi: import('../../models').RoiOverview }>(),
    'Load Roi Failure': props<{ error: ApplicationError }>(),

    'Load Evaluation': emptyProps(),
    'Load Evaluation Success': props<{ report: EvaluationReport }>(),
    'Load Evaluation Failure': props<{ error: ApplicationError }>(),

    Reset: emptyProps(),
  },
});
