import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { FailureListItem, FailureSeverity } from '../../models';
import type { ElementHeat, ProcessDefinitionOption } from '../process-map.service';

export interface ProcessMapState {
  // Process definitions dropdown
  readonly definitionsStatus: OperationStatus;
  readonly definitions: readonly ProcessDefinitionOption[];
  readonly definitionsError: ApplicationError | null;

  // Filter
  readonly selectedProcessDefinitionId: string | null;
  readonly from: string | null;
  readonly to: string | null;
  readonly severityFilter: readonly FailureSeverity[];

  // BPMN
  readonly bpmnStatus: OperationStatus;
  readonly bpmnXml: string | null;
  readonly bpmnError: ApplicationError | null;

  // Heatmap
  readonly heatmapStatus: OperationStatus;
  readonly heatmap: ReadonlyMap<string, ElementHeat>;
  readonly heatmapError: ApplicationError | null;

  // Selected element + failures at element
  readonly selectedElementId: string | null;
  readonly elementFailuresStatus: OperationStatus;
  readonly elementFailures: readonly FailureListItem[];
  readonly elementFailuresError: ApplicationError | null;
}

export const initialProcessMapState: ProcessMapState = {
  definitionsStatus: 'idle',
  definitions: [],
  definitionsError: null,

  selectedProcessDefinitionId: null,
  from: null,
  to: null,
  severityFilter: [],

  bpmnStatus: 'idle',
  bpmnXml: null,
  bpmnError: null,

  heatmapStatus: 'idle',
  heatmap: new Map(),
  heatmapError: null,

  selectedElementId: null,
  elementFailuresStatus: 'idle',
  elementFailures: [],
  elementFailuresError: null,
};
