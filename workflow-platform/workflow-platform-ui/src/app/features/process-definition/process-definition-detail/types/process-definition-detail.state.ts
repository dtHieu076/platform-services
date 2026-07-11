import {
  ProcessDefinitionDetailResponse,
  VersionDiffResponse,
  BackgroundJobResponse,
  ReferencedTopicResponse,
} from '../../../../core/api';

export interface ProcessDefinitionDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ProcessDefinitionDetailResponse | null;
  error: any | null;

  lastLoadParams: { id: string; includeBpmn: boolean; includeVersions: boolean } | null;

  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
  lastSuspendedInstanceCount: number | null;

  versionXmlStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  versionXmlMap: Record<number, string>;
  versionXmlError: any | null;

  referencedTopicsStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  referencedTopics: ReferencedTopicResponse[];
  referencedTopicsError: any | null;

  diffStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  diffResult: VersionDiffResponse | null;
  diffError: any | null;

  migrationStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  migrationResult: BackgroundJobResponse | null;
  migrationError: any | null;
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
};