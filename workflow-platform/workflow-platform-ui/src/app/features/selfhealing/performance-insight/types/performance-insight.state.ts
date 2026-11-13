import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type {
  DiagnosisType,
  PerformanceAlertConfig,
  PerformanceFeedback,
  PerformanceInsightDetail,
  PerformanceInsightListItem,
  PerformanceInsightStatus,
  PerformanceInsightSummary,
  SystemHealth,
  WatchElement,
} from '../../models';

export type PerformanceTab = 'insights' | 'watchlist' | 'settings';

export interface PerformanceInsightFilter {
  readonly status?: PerformanceInsightStatus;
  readonly elementId?: string;
  readonly from?: string;
  readonly to?: string;
  readonly diagnosisType?: DiagnosisType;
  readonly page: number;
  readonly pageSize: number;
}

export interface PerformanceInsightState {
  readonly listStatus: OperationStatus;
  readonly items: readonly PerformanceInsightListItem[];
  readonly pagination: Pagination | null;
  readonly filter: PerformanceInsightFilter;
  readonly listError: ApplicationError | null;

  readonly summary: PerformanceInsightSummary | null;

  readonly detailStatus: OperationStatus;
  readonly detail: PerformanceInsightDetail | null;
  readonly detailError: ApplicationError | null;

  readonly feedbackStatus: OperationStatus;
  readonly feedbackError: ApplicationError | null;
  readonly lastFeedbackSubmitted: {
    readonly insightId: string;
    readonly feedback: PerformanceFeedback;
    readonly at: number;
  } | null;

  readonly activeTab: PerformanceTab;
  readonly healthStatus: OperationStatus;
  readonly health: SystemHealth | null;
  readonly healthError: ApplicationError | null;

  readonly watchlistStatus: OperationStatus;
  readonly watchlist: readonly WatchElement[];
  readonly watchlistError: ApplicationError | null;

  readonly alertConfig: PerformanceAlertConfig | null;
  readonly alertConfigStatus: OperationStatus;
  readonly alertConfigError: ApplicationError | null;
}

export const initialPerformanceInsightFilter: PerformanceInsightFilter = {
  page: 1,
  pageSize: 20,
};

export const initialPerformanceInsightState: PerformanceInsightState = {
  listStatus: 'idle',
  items: [],
  pagination: null,
  filter: initialPerformanceInsightFilter,
  listError: null,

  summary: null,

  detailStatus: 'idle',
  detail: null,
  detailError: null,

  feedbackStatus: 'idle',
  feedbackError: null,
  lastFeedbackSubmitted: null,

  activeTab: 'insights',
  healthStatus: 'idle',
  health: null,
  healthError: null,

  watchlistStatus: 'idle',
  watchlist: [],
  watchlistError: null,

  alertConfig: null,
  alertConfigStatus: 'idle',
  alertConfigError: null,
};
