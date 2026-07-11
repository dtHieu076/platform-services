import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { WebhookListActions } from "./webhook-list.action";
import { WebhookService } from "../../../../core/api";

@Injectable()
export class WebhookListEffects {
  constructor(
    private actions$: Actions,
    private webhookService: WebhookService,
  ) { }

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.loadList),
      switchMap(({ filter }) =>
        this.webhookService.list("dev", filter.page || 1, filter.pageSize || 20).pipe(
          map((response) => WebhookListActions.loadListSuccess({ response })),
          catchError((error) => of(WebhookListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  create$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.create),
      switchMap(({ request }) =>
        this.webhookService.create("dev", request).pipe(
          map((response) => WebhookListActions.createSuccess({ response: response.data! })),
          catchError((error) => of(WebhookListActions.createFailure({ error }))),
        ),
      ),
    ),
  );

  delete$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.delete),
      switchMap(({ id }) =>
        this.webhookService._delete("dev", id).pipe(
          map(() => WebhookListActions.deleteSuccess({ id })),
          catchError((error) => of(WebhookListActions.deleteFailure({ error }))),
        ),
      ),
    ),
  );
}
