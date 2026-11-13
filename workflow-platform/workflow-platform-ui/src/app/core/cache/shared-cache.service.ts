import { computed, inject, Injectable, signal, WritableSignal } from '@angular/core';
import { finalize, map, Observable, of, shareReplay, tap } from 'rxjs';

import { EnvContextService } from '../context/env-context.service';
import { TeamResponse, UserResponse } from '../../features/user/models';
import { TeamService } from '../../features/user/services/team.service';
import { UserService } from '../../features/user/services/user.service';
import { TopicResponse } from '../../features/topic/models';
import { TopicService } from '../../features/topic/services/topic.service';
import { TagsMasterResponse } from '../../features/process-definition/models';
import { ProcessDefinitionService } from '../../features/process-definition/services/process-definition.service';

interface Entry<T> {
    data: T[];
    loadedAt: number | null;
    loading: boolean;
}

const empty = <T>(): Entry<T> => ({
    data: [],
    loadedAt: null,
    loading: false,
});

/**
 * Cache dữ liệu tham chiếu dùng chung.
 *
 * Dữ liệu được lưu trong 5 phút.
 * Component hoặc Facade chỉ cần gọi phương thức ensure tương ứng.
 */
@Injectable({
    providedIn: 'root',
})
export class SharedCacheService {
    private static readonly TTL_MS = 5 * 60 * 1000;

    private readonly teamApi = inject(TeamService);
    private readonly userApi = inject(UserService);
    private readonly topicApi = inject(TopicService);
    private readonly processDefinitionApi = inject(ProcessDefinitionService);
    private readonly environment = inject(EnvContextService);

    private readonly teamsEntry = signal<Entry<TeamResponse>>(empty<TeamResponse>());
    private readonly usersEntry = signal<Entry<UserResponse>>(empty<UserResponse>());
    private readonly topicsEntry = signal<Entry<TopicResponse>>(empty<TopicResponse>());
    private readonly tagsMasterEntry = signal<Entry<TagsMasterResponse>>(empty<TagsMasterResponse>());
    private readonly inflight = new Map<WritableSignal<Entry<unknown>>, Observable<unknown[]>>();

    readonly teams = computed<TeamResponse[]>(() => this.teamsEntry().data);
    readonly users = computed<UserResponse[]>(() => this.usersEntry().data);
    readonly topics = computed<TopicResponse[]>(() => this.topicsEntry().data);
    readonly tagsMaster = computed<TagsMasterResponse[]>(() => this.tagsMasterEntry().data);

    readonly teamsLoading = computed<boolean>(() => this.teamsEntry().loading);
    readonly usersLoading = computed<boolean>(() => this.usersEntry().loading);
    readonly topicsLoading = computed<boolean>(() => this.topicsEntry().loading);
    readonly tagsMasterLoading = computed<boolean>(() => this.tagsMasterEntry().loading);

    ensureTeams(force = false): Observable<TeamResponse[]> {
        return this.ensure(
            this.teamsEntry,
            force,
            () =>
                this.teamApi
                    .teamList({
                        page: 1,
                        pageSize: 100,
                        status: 'active',
                        sortBy: 'displayName',
                        sortDir: 'asc',
                    })
                    .pipe(
                        map(response =>
                            response.data.map(team => ({
                                id: team.id,
                                name: team.name,
                                displayName: team.displayName,
                                description: team.description ?? undefined,
                                createdAt: team.createdAt,
                            })),
                        ),
                    ),
        );
    }

    ensureUsers(force = false): Observable<UserResponse[]> {
        return this.ensure(
            this.usersEntry,
            force,
            () => this.userApi.userList(1, 1000).pipe(
                map((response) => response.data ?? []),
            ),
        );
    }

    ensureTopics(force = false): Observable<TopicResponse[]> {
        return this.ensure(
            this.topicsEntry,
            force,
            () => this.topicApi.list(1, 1000).pipe(
                map((response) => response.data ?? []),
            ),
        );
    }

    ensureTagsMaster(force = false): Observable<TagsMasterResponse[]> {
        return this.ensure(
            this.tagsMasterEntry,
            force,
            () => this.processDefinitionApi
                .processDefinitionListMasterTags(
                    this.environment.current(),
                    1,
                    1000,
                    undefined,
                )
                .pipe(
                    map((response) => response.data ?? []),
                ),
        );
    }

    invalidateTeams(): void {
        this.teamsEntry.set(empty<TeamResponse>());
    }

    invalidateUsers(): void {
        this.usersEntry.set(empty<UserResponse>());
    }

    invalidateTopics(): void {
        this.topicsEntry.set(empty<TopicResponse>());
    }

    invalidateTagsMaster(): void {
        this.tagsMasterEntry.set(empty<TagsMasterResponse>());
    }

    invalidateAll(): void {
        this.invalidateTeams();
        this.invalidateUsers();
        this.invalidateTopics();
        this.invalidateTagsMaster();
    }

    private ensure<T>(
        entrySignal: WritableSignal<Entry<T>>,
        force: boolean,
        loader: () => Observable<T[]>,
    ): Observable<T[]> {
        const currentEntry = entrySignal();

        if (
            !force &&
            currentEntry.loadedAt !== null &&
            Date.now() - currentEntry.loadedAt < SharedCacheService.TTL_MS
        ) {
            return of(currentEntry.data);
        }

        if (!force) {
            const existing = this.inflight.get(entrySignal as WritableSignal<Entry<unknown>>) as Observable<T[]> | undefined;
            if (existing) return existing;
        }

        entrySignal.update((entry) => ({
            ...entry,
            loading: true,
        }));

        const request$ = loader().pipe(
            tap((data) => {
                entrySignal.set({
                    data,
                    loadedAt: Date.now(),
                    loading: false,
                });
            }),
            finalize(() => {
                entrySignal.update((entry) => ({
                    ...entry,
                    loading: false,
                }));
                this.inflight.delete(entrySignal as WritableSignal<Entry<unknown>>);
            }),
            shareReplay({ bufferSize: 1, refCount: false }),
        );

        this.inflight.set(entrySignal as WritableSignal<Entry<unknown>>, request$ as Observable<unknown[]>);
        return request$;
    }
}