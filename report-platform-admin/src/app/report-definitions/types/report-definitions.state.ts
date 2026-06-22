import { ReportDefinition } from '../../shared/types/report-definition.model';
import { LoadingState } from '../../shared/types/common.model';

export interface ReportDefinitionState {
  definitions: ReportDefinition[];
  status: LoadingState;
  error: string | null;
}

export const initialReportDefinitionState: ReportDefinitionState = {
  definitions: [],
  status: 'idle',
  error: null
};
