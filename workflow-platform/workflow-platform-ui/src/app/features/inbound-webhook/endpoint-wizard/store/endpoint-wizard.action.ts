import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { WebhookEndpointResponse } from '../../models'; // ← đổi import
import { PayloadMappingRow, WizardDraft, WizardStep } from '../types/endpoint-wizard.state';

export const EndpointWizardActions = createActionGroup({
  source: 'InboundWebhookWizard',
  events: {
    'Go To Step': props<{ step: WizardStep }>(),
    'Next Step': emptyProps(),
    'Previous Step': emptyProps(),
    'Patch Draft': props<{ patch: Partial<WizardDraft> }>(),
    'Add Mapping Row': emptyProps(),
    'Remove Mapping Row': props<{ id: string }>(),
    'Update Mapping Row': props<{ id: string; variable?: string; path?: string }>(),
    Submit: emptyProps(),
    'Submit Success': props<{ endpoint: WebhookEndpointResponse }>(),
    'Submit Failure': props<{ error: ApplicationError }>(),
    'Clear Submit Error': emptyProps(),
    Reset: emptyProps(),
  },
});
