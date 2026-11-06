import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { FailureListItem, FailureSeverity } from '../../models';
import type { ElementHeat, ProcessDefinitionOption } from '../process-map.service';

export const ProcessMapActions = createActionGroup({
  source: 'ProcessMap',
  events: {
    'Load Definitions': emptyProps(),
    'Load Definitions Success': props<{ items: ProcessDefinitionOption[] }>(),
    'Load Definitions Failure': props<{ error: ApplicationError }>(),

    'Select Process Definition': props<{ id: string }>(),
    'Change Time Range': props<{ from: string | null; to: string | null }>(),
    'Change Severity Filter': props<{ severity: FailureSeverity[] }>(),

    'Load Bpmn': props<{ processDefinitionId: string }>(),
    'Load Bpmn Success': props<{ xml: string }>(),
    'Load Bpmn Failure': props<{ error: ApplicationError }>(),

    'Load Heatmap': emptyProps(),
    'Load Heatmap Success': props<{ heatmap: ElementHeat[] }>(),
    'Load Heatmap Failure': props<{ error: ApplicationError }>(),

    'Select Element': props<{ elementId: string }>(),
    'Clear Selected Element': emptyProps(),
    'Load Element Failures': props<{ elementId: string }>(),
    'Load Element Failures Success': props<{ items: FailureListItem[] }>(),
    'Load Element Failures Failure': props<{ error: ApplicationError }>(),

    Reset: emptyProps(),
  },
});
