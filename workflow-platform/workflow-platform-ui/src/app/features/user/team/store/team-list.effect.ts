import {
    Injectable,
    inject,
} from '@angular/core';

import {
    Actions,
    createEffect,
    ofType,
} from '@ngrx/effects';

import {
    Store,
} from '@ngrx/store';

import {
    catchError,
    map,
    of,
    switchMap,
    tap,
    withLatestFrom,
} from 'rxjs';

import {
    SharedCacheService,
} from '../../../../core/cache/shared-cache.service';

import {
    normalizeApiError,
} from '../../../../core/http/http-error.util';

import {
    TeamService,
} from '../../services/team.service';

import {
    TeamListActions,
} from './team-list.action';

import {
    selectTeamListFilter,
} from './team-list.reducer';

@Injectable()
export class TeamListEffects {

    private readonly actions$ =
        inject(Actions);

    private readonly store =
        inject(Store);

    private readonly teamService =
        inject(TeamService);

    private readonly sharedCache =
        inject(SharedCacheService);

    readonly loadList$ =
        createEffect(() =>
            this.actions$.pipe(
                ofType(
                    TeamListActions.loadList,
                ),
                switchMap(
                    ({ filter }) =>
                        this.teamService
                            .teamList(filter)
                            .pipe(
                                map(response =>
                                    TeamListActions
                                        .loadListSuccess({
                                            items:
                                                response.data,
                                            pagination:
                                                response.pagination,
                                        }),
                                ),
                                catchError(error =>
                                    of(
                                        TeamListActions
                                            .loadListFailure({
                                                error:
                                                    normalizeApiError(
                                                        error,
                                                    ),
                                            }),
                                    ),
                                ),
                            ),
                ),
            ),
        );

    readonly createTeam$ =
        createEffect(() =>
            this.actions$.pipe(
                ofType(
                    TeamListActions.createTeam,
                ),
                switchMap(
                    ({ request }) =>
                        this.teamService
                            .teamCreate(request)
                            .pipe(
                                map(response => {
                                    if (
                                        response.success !== true
                                        || !response.data
                                    ) {
                                        throw new Error(
                                            'Phản hồi tạo Team không hợp lệ.',
                                        );
                                    }

                                    return TeamListActions
                                        .createTeamSuccess({
                                            team:
                                                response.data,
                                        });
                                }),
                                catchError(error =>
                                    of(
                                        TeamListActions
                                            .createTeamFailure({
                                                error:
                                                    normalizeApiError(
                                                        error,
                                                    ),
                                            }),
                                    ),
                                ),
                            ),
                ),
            ),
        );

    readonly reloadAfterCreate$ =
        createEffect(() =>
            this.actions$.pipe(
                ofType(
                    TeamListActions
                        .createTeamSuccess,
                ),
                tap(() => {
                    this.sharedCache
                        .invalidateTeams();
                }),
                withLatestFrom(
                    this.store.select(
                        selectTeamListFilter,
                    ),
                ),
                map(([, filter]) =>
                    TeamListActions.loadList({
                        filter,
                    }),
                ),
            ),
        );

    readonly reloadForFilterChange$ =
        createEffect(() =>
            this.actions$.pipe(
                ofType(
                    TeamListActions.changePage,
                    TeamListActions
                        .changePageSize,
                    TeamListActions
                        .changeSearch,
                    TeamListActions
                        .changeStatus,
                    TeamListActions
                        .changeSort,
                ),
                withLatestFrom(
                    this.store.select(
                        selectTeamListFilter,
                    ),
                ),
                map(([, filter]) =>
                    TeamListActions.loadList({
                        filter,
                    }),
                ),
            ),
        );

    readonly refresh$ =
        createEffect(() =>
            this.actions$.pipe(
                ofType(
                    TeamListActions.refresh,
                ),
                withLatestFrom(
                    this.store.select(
                        selectTeamListFilter,
                    ),
                ),
                map(([, filter]) =>
                    TeamListActions.loadList({
                        filter,
                    }),
                ),
            ),
        );
}