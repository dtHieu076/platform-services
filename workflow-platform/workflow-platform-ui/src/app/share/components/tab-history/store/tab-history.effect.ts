import { inject, Injectable } from '@angular/core';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { filter, map, tap, withLatestFrom } from 'rxjs/operators';
import { TabHistoryActions } from './tab-history.action';
import { selectActiveTabId, tabHistoryFeature } from './tab-history.reducer';

@Injectable()
export class TabHistoryEffects {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store);

  /**
   * Lắng nghe mọi NavigationEnd, đọc leaf route để lấy `data.title` và `data.icon`.
   * Chỉ dispatch Upsert Tab khi route có `title` — route redirect/không khai báo sẽ bị bỏ qua.
   */
  readonly syncWithRouter$ = createEffect(() =>
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map(() => this.resolveLeafRoute()),
      filter((leaf) => !!leaf?.snapshot.data['title']),
      map((leaf) => {
        const data = leaf!.snapshot.data;
        const url = this.router.url.split(/[?#]/)[0];

        return TabHistoryActions.upsertTab({
          tab: {
            id: url,
            title: data['title'] as string,
            icon: (data['icon'] as string) ?? undefined,
            translateTitle: data['translateTitle'] !== false,
          },
        });
      }),
    ),
  );

  /**
   * Sau khi tab active thay đổi (do user đóng tab hoặc dispatch), điều hướng browser tới tab đó.
   * Không điều hướng nếu URL đã trùng để tránh vòng lặp.
   */
  readonly navigateToActiveTab$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(TabHistoryActions.closeTab, TabHistoryActions.closeOtherTabs, TabHistoryActions.closeAllTabs),
        withLatestFrom(this.store.select(selectActiveTabId)),
        tap(([, activeId]) => {
          const current = this.router.url.split(/[?#]/)[0];
          const target = activeId ?? '/dashboard';

          if (current !== target) {
            void this.router.navigateByUrl(target);
          }
        }),
      ),
    { dispatch: false },
  );

  private resolveLeafRoute(): ActivatedRoute | null {
    let current: ActivatedRoute | null = this.route.root;
    while (current?.firstChild) {
      current = current.firstChild;
    }
    return current?.outlet === 'primary' ? current : null;
  }
}
