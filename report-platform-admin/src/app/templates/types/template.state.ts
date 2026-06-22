import { ReportTemplate } from '../../shared/types/template.model';
import { LoadingState } from '../../shared/types/common.model';

export interface TemplateState {
  templates: ReportTemplate[];
  status: LoadingState;
  error: string | null;
}

export const initialTemplateState: TemplateState = {
  templates: [],
  status: 'idle',
  error: null
};
