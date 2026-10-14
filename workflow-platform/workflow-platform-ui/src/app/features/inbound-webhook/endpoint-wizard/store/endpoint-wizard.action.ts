import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { ApplicationError } from '../../../../core/http/http-error.util';
import { WebhookEndpointCreatedResponse } from '../../models';
import { PayloadMappingRow, WizardDraft, WizardStep } from '../types/endpoint-wizard.state';

export const EndpointWizardActions = createActionGroup({
  source: 'InboundWebhookWizard',
  events: {
    // ============================================================
    // Navigation
    // ============================================================
    'Go To Step': props<{ step: WizardStep }>(),
    'Next Step': emptyProps(),
    'Previous Step': emptyProps(),

    // ============================================================
    // Draft mutations
    // ============================================================
    'Patch Draft': props<{ patch: Partial<WizardDraft> }>(),

    // Mapping rows
    'Add Mapping Row': emptyProps(),
    'Remove Mapping Row': props<{ id: string }>(),
    'Update Mapping Row': props<{ id: string; variable?: string; path?: string }>(),

    // ============================================================
    // Submit
    // ============================================================
    Submit: emptyProps(),
    'Submit Success': props<{ response: WebhookEndpointCreatedResponse }>(),
    'Submit Failure': props<{ error: ApplicationError }>(),

    'Clear Submit Error': emptyProps(),

    // ============================================================
    // Reset
    // ============================================================
    Reset: emptyProps(),
  },
});
