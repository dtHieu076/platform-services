import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, tap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { CreateWebhookEndpointRequest, WebhookActionType, WebhookProvider } from '../../models';
import { InboundWebhookService } from '../../services/inbound-webhook.service';
import { EndpointWizardState, PayloadMappingRow } from '../types/endpoint-wizard.state';
import { EndpointWizardActions } from './endpoint-wizard.action';
import { selectEndpointWizardState } from './endpoint-wizard.reducer';

@Injectable()
export class EndpointWizardEffects {
  private readonly actions$ = inject(Actions);
  private readonly service = inject(InboundWebhookService);
  private readonly store = inject(Store<{ endpointWizard: EndpointWizardState }>);
  private readonly toast = inject(ToastService);

  readonly submit$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EndpointWizardActions.submit),
      withLatestFrom(this.store.select(selectEndpointWizardState)),
      switchMap(([, state]) => {
        const request = buildRequest(state);
        return this.service.create(request).pipe(
          map((response) => {
            if (!response.data) {
              throw new Error('Empty response');
            }
            return EndpointWizardActions.submitSuccess({ endpoint: response.data });
          }),
          catchError((error) =>
            of(
              EndpointWizardActions.submitFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        );
      }),
    ),
  );

  readonly toastOnFailure$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(EndpointWizardActions.submitFailure),
        tap(({ error }) => {
          this.toast.error(error?.message || 'Không tạo được webhook endpoint');
        }),
      ),
    { dispatch: false },
  );
}

// ============================================================
// Build request
// ============================================================

function buildRequest(state: EndpointWizardState): CreateWebhookEndpointRequest {
  const d = state.draft;

  if (!d.provider) throw new Error('Provider is required');
  if (!d.actionType) throw new Error('Action type is required');
  if (!d.checksumKey || d.checksumKey.trim().length < 8) {
    throw new Error('Checksum key is required (min 8 characters)');
  }

  const mapping: Record<string, string> = {};
  for (const row of d.payloadMapping) {
    const variable = row.variable.trim();
    const path = row.path.trim();
    if (variable && path) mapping[variable] = path;
  }

  const allowlist = parseAllowlist(d.ipAllowlist);
  const actionType = d.actionType as WebhookActionType;
  const provider = d.provider as WebhookProvider;

  const base = {
    name: d.name.trim(),
    description: d.description.trim() || undefined,
    provider,
    checksumKey: d.checksumKey.trim(), // ← THÊM
    actionType,
    payloadMapping: Object.keys(mapping).length > 0 ? mapping : undefined,
    ipAllowlist: allowlist.length > 0 ? allowlist : undefined,
    rateLimitPerMin: d.rateLimitPerMin,
    ownerTeamId: d.ownerTeamId,
  };

  if (actionType === 'start_process') {
    return { ...base, targetProcessKey: d.targetProcessKey.trim() };
  }
  if (actionType === 'correlate_message') {
    return { ...base, targetMessageName: d.targetMessageName.trim() };
  }
  return { ...base, targetSignalName: d.targetSignalName.trim() };
}

function parseAllowlist(raw: string): string[] {
  if (!raw) return [];
  return raw
    .split(/[\n,]+/)
    .map((s) => s.trim())
    .filter((s) => s.length > 0);
}

export { buildRequest, parseAllowlist };
