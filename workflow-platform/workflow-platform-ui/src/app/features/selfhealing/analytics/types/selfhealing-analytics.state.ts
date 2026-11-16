import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type {
  AnalyticsOverview,
  AutoFixRatePoint,
  EvaluationReport,
  LlmUsagePoint,
  MttrPoint,
  SilentErrorPoint,
  WrongActionItem,
} from '../../models';

export type AnalyticsPreset = '7d' | '30d' | '90d' | 'custom';
export type AnalyticsGranularity = 'hour' | 'day' | 'week' | 'month';

export interface AnalyticsRange {
  readonly from: string;
  readonly to: string;
}

export interface SelfhealingAnalyticsState {
  readonly preset: AnalyticsPreset;
  readonly range: AnalyticsRange;
  readonly granularity: AnalyticsGranularity;

  readonly overviewStatus: OperationStatus;
  readonly overview: AnalyticsOverview | null;
  readonly overviewError: ApplicationError | null;

  readonly mttrStatus: OperationStatus;
  readonly mttrPoints: readonly MttrPoint[];
  readonly mttrError: ApplicationError | null;

  readonly autoFixStatus: OperationStatus;
  readonly autoFixPoints: readonly AutoFixRatePoint[];
  readonly autoFixError: ApplicationError | null;

  readonly llmUsageStatus: OperationStatus;
  readonly llmUsagePoints: readonly LlmUsagePoint[];
  readonly llmUsageError: ApplicationError | null;

  readonly wrongActionsStatus: OperationStatus;
  readonly wrongActions: readonly WrongActionItem[];
  readonly wrongActionsError: ApplicationError | null;

  readonly silentErrorsStatus: OperationStatus;
  readonly silentErrorsPoints: readonly SilentErrorPoint[];
  readonly silentErrorsError: ApplicationError | null;

  readonly evaluationStatus: OperationStatus;
  readonly evaluation: EvaluationReport | null;
  readonly evaluationError: ApplicationError | null;

  readonly roiStatus: OperationStatus;
  readonly roi: import('../../models').RoiOverview | null;
  readonly roiError: ApplicationError | null;
}

function makeDefaultRange(): AnalyticsRange {
  const to = new Date();
  const from = new Date(to.getTime() - 7 * 24 * 3600 * 1000);
  return { from: from.toISOString(), to: to.toISOString() };
}

export const initialSelfhealingAnalyticsState: SelfhealingAnalyticsState = {
  preset: '7d',
  range: makeDefaultRange(),
  granularity: 'day',

  overviewStatus: 'idle',
  overview: null,
  overviewError: null,

  mttrStatus: 'idle',
  mttrPoints: [],
  mttrError: null,

  autoFixStatus: 'idle',
  autoFixPoints: [],
  autoFixError: null,

  llmUsageStatus: 'idle',
  llmUsagePoints: [],
  llmUsageError: null,

  wrongActionsStatus: 'idle',
  wrongActions: [],
  wrongActionsError: null,

  silentErrorsStatus: 'idle',
  silentErrorsPoints: [],
  silentErrorsError: null,

  evaluationStatus: 'idle',
  evaluation: null,
  evaluationError: null,

  roiStatus: 'idle',
  roi: null,
  roiError: null,
};
