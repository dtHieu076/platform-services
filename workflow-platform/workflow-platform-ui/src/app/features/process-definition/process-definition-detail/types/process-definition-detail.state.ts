import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import {
  BpmnReview,
  ProcessDefinitionDetailResponse,
  VersionDiffResponse,
  ReferencedTopicResponse,
} from '../../models';
import { BackgroundJobResponse } from '../../../background-job/public-api';

export interface ProcessDefinitionDetailState {
  status: OperationStatus;
  detail: ProcessDefinitionDetailResponse | null;
  error: ApplicationError | null;

  lastLoadParams: { id: string } | null;

  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
  lastSuspendedInstanceCount: number | null;

  versionXmlStatus: OperationStatus;
  versionXmlMap: Record<number, string>;
  versionXmlError: ApplicationError | null;

  referencedTopicsStatus: OperationStatus;
  referencedTopics: ReferencedTopicResponse[];
  referencedTopicsError: ApplicationError | null;

  diffStatus: OperationStatus;
  diffResult: VersionDiffResponse | null;
  diffError: ApplicationError | null;

  migrationStatus: OperationStatus;
  migrationResult: BackgroundJobResponse | null;
  migrationError: ApplicationError | null;

  reviewStatus: OperationStatus;
  reviewsByVersion: Record<number, BpmnReview | null>;
  reviewError: ApplicationError | null;
  acceptingFindingIds: string[];
  dismissingFindingIds: string[];

  readonly performanceInsightsStatus: OperationStatus;
  readonly performanceInsights: import('../../../selfhealing/models').PerformanceInsightListItem[];
  readonly performanceInsightsError: ApplicationError | null;
}

export const initialProcessDefinitionDetailState: ProcessDefinitionDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  lastLoadParams: null,
  actionStatus: 'idle',
  actionError: null,
  lastSuspendedInstanceCount: null,
  versionXmlStatus: 'idle',
  versionXmlMap: {},
  versionXmlError: null,
  referencedTopicsStatus: 'idle',
  referencedTopics: [],
  referencedTopicsError: null,
  diffStatus: 'idle',
  diffResult: null,
  diffError: null,
  migrationStatus: 'idle',
  migrationResult: null,
  migrationError: null,
  reviewStatus: 'idle',
  reviewsByVersion: {},
  reviewError: null,
  acceptingFindingIds: [],
  dismissingFindingIds: [],

  performanceInsightsStatus: 'idle',
  performanceInsights: [],
  performanceInsightsError: null,
};
