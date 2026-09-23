import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { WebhookService } from '../services/webhook.service';
import { WebhookListActions } from './webhook-list.action';

@Injectable()
export class WebhookListEffects {
  constructor(private readonly actions$: Actions, private readonly webhookService: WebhookService) {}
  loadList$ = createEffect(() => this.actions$.pipe(
    ofType(WebhookListActions.loadList),
    switchMap(({ filter }) => this.webhookService.list(filter).pipe(
      map(response => WebhookListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
      catchError(error => of(WebhookListActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));
  create$ = createEffect(() => this.actions$.pipe(
    ofType(WebhookListActions.create),
    switchMap(({ request }) => this.webhookService.create(request).pipe(
      map(response => WebhookListActions.createSuccess({ response: response.data! })),
      catchError(error => of(WebhookListActions.createFailure({ error:normalizeApiError(error)}))),
    )),
  ));
  delete$ = createEffect(() => this.actions$.pipe(
    ofType(WebhookListActions.delete),
    switchMap(({ id }) => this.webhookService.delete(id).pipe(
      map(() => WebhookListActions.deleteSuccess({ id })),
      catchError(error => of(WebhookListActions.deleteFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
