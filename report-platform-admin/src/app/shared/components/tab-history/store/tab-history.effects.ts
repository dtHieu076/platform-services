import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Router, NavigationEnd, ActivatedRoute } from '@angular/router';
import { Store } from '@ngrx/store';
import { filter, map, tap, withLatestFrom } from 'rxjs/operators';
import { TabHistoryActions } from './tab-history.actions';
import { selectActiveTabId } from './tab-history.selectors';

@Injectable()
export class TabHistoryEffects {
  private actions$ = inject(Actions);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private store = inject(Store);

  listenRouterChange$ = createEffect(() =>
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map(() => {
        let route = this.activatedRoute.root;
        while (route.firstChild) {
          route = route.firstChild;
        }

        if (route.outlet !== 'primary') return { type: 'NO_ACTION' };

        const id = this.router.url.split(/[?#]/)[0];
        const title = route.snapshot.data['title'];
        const icon = route.snapshot.data['icon'] || 'heroDocument';
        const parents = route.snapshot.data['breadcrumbs'] || [];

        if (!title) {
          return { type: 'NO_ACTION' };
        }

        return TabHistoryActions.upsertTabAndBreadcrumb({
          tab: { id, title, icon },
          breadcrumb: { parents, current: title, icon }
        });
      })
    ),
    { dispatch: true }
  );

  navigateAfterClose$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TabHistoryActions.closeTab),
      withLatestFrom(this.store.select(selectActiveTabId)),
      tap(([action, activeTabId]) => {
        if (activeTabId) {
          this.router.navigateByUrl(activeTabId);
        } else {
          this.router.navigate(['/']);
        }
      })
    ),
    { dispatch: false }
  );
}
