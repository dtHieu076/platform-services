import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DeployProcessDefinitionRequest, ProcessDefinitionResponse } from '../../../../core/api';

export const ProcessDefinitionDeployFormActions = createActionGroup({
  source: 'ProcessDefinitionDeployForm',
  events: {
    'Deploy': props<{ file: File; request: DeployProcessDefinitionRequest }>(),
    'Deploy Success': props<{ response: ProcessDefinitionResponse }>(),
    'Deploy Failure': props<{ error: any }>(),
    'Validate': props<{ file: File }>(),
    'Validate Success': props<{ response: any }>(),
    'Validate Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
