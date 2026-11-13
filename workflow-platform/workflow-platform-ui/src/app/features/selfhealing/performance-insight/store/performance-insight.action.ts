import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type {
  PerformanceAlertConfig,
  PerformanceFeedback,
  PerformanceInsightDetail,
  PerformanceInsightListItem,
  SystemHealth,
  WatchElement,
} from '../../models';
import type { PerformanceInsightFilter } from '../types/performance-insight.state';

export const PerformanceInsightActions = createActionGroup({
  source: 'PerformanceInsight',
  events: {
    'Set Tab': props<{ tab: 'insights' | 'watchlist' | 'settings' }>(),

    'Load Health': emptyProps(),
    'Load Health Success': props<{ health: SystemHealth }>(),
    'Load Health Failure': props<{ error: ApplicationError }>(),

    'Load Watchlist': emptyProps(),
    'Load Watchlist Success': props<{ elements: WatchElement[] }>(),
    'Load Watchlist Failure': props<{ error: ApplicationError }>(),

    'Load Alert Config': emptyProps(),
    'Load Alert Config Success': props<{ config: PerformanceAlertConfig }>(),
    'Load Alert Config Failure': props<{ error: ApplicationError }>(),

    'Save Alert Config': props<{ config: PerformanceAlertConfig }>(),
    'Save Alert Config Success': props<{ config: PerformanceAlertConfig }>(),
    'Save Alert Config Failure': props<{ error: ApplicationError }>(),

    'Load List': props<{ filter?: Partial<PerformanceInsightFilter> }>(),
    'Load List Success': props<{
      items: PerformanceInsightListItem[];
      pagination: Pagination | null;
    }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),
    'Change Filter': props<{ patch: Partial<PerformanceInsightFilter> }>(),
    Refresh: emptyProps(),

    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ detail: PerformanceInsightDetail }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),

    'Submit Feedback': props<{ id: string; feedback: PerformanceFeedback }>(),
    'Submit Feedback Success': props<{ id: string; feedback: PerformanceFeedback }>(),
    'Submit Feedback Failure': props<{ error: ApplicationError }>(),

    'Clear Feedback Error': emptyProps(),

    Reset: emptyProps(),
  },
});
