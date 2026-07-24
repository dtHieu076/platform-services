import { Injectable, inject, signal, computed } from "@angular/core";
import { Observable, of, tap, map } from "rxjs";
import {
  TeamService, TeamResponse,
  UserService, UserResponse,
  TopicService, TopicResponse,
  TagsMasterResponse, ProcessDefinitionService
} from "../api";
import { EnvContextService } from "../context/env-context.service";

interface Entry<T> { data: T[]; loadedAt: number | null; loading: boolean; }
const empty = <T>(): Entry<T> => ({ data: [], loadedAt: null, loading: false });

/**
 * Cache tham chieu dung chung. TTL 5 phut.
 * Component picker chi can goi ensureXxx().
 */
@Injectable({ providedIn: "root" })
export class SharedCacheService {
  private readonly teamApi = inject(TeamService);
  private readonly userApi = inject(UserService);
  private readonly topicApi = inject(TopicService);
  private readonly env = inject(EnvContextService);
  private readonly TTL = 5 * 60 * 1000;

  private readonly _teams = signal<Entry<TeamResponse>>(empty());
  private readonly _users = signal<Entry<UserResponse>>(empty());
  private readonly _topics = signal<Entry<TopicResponse>>(empty());

  readonly teams = computed(() => this._teams().data);
  readonly users = computed(() => this._users().data);
  readonly topics = computed(() => this._topics().data);
  readonly teamsLoading = computed(() => this._teams().loading);
  readonly usersLoading = computed(() => this._users().loading);
  readonly topicsLoading = computed(() => this._topics().loading);


  private readonly processDefApi = inject(ProcessDefinitionService);
  private readonly _tagsMaster = signal<Entry<TagsMasterResponse>>(empty());
  readonly tagsMaster = computed(() => this._tagsMaster().data);


  ensureTagsMaster(force = false): Observable<TagsMasterResponse[]> {
    return this.ensure(this._tagsMaster, force, () =>
      this.processDefApi.processDefinitionListMasterTags(1, 1000, undefined).pipe(map((r: any) => r.data ?? []))
    );
  }

  invalidateTagsMaster(): void {
    this._tagsMaster.set(empty());
  }

  ensureTeams(force = false): Observable<TeamResponse[]> {
    return this.ensure(this._teams, force, () =>
      this.teamApi.teamList(1, 1000).pipe(map(r => r.data || [])));
  }
  ensureUsers(force = false): Observable<UserResponse[]> {
    return this.ensure(this._users, force, () =>
      this.userApi.userList(1, 1000).pipe(map(r => r.data || [])));
  }
  ensureTopics(force = false): Observable<TopicResponse[]> {
    return this.ensure(this._topics, force, () =>
      this.topicApi.topicList(this.env.current(), 1, 1000).pipe(map(r => r.data || [])));
  }

  invalidateTeams(): void { this._teams.set(empty()); }
  invalidateUsers(): void { this._users.set(empty()); }
  invalidateTopics(): void { this._topics.set(empty()); }

  private ensure<T>(sig: any, force: boolean, loader: () => Observable<T[]>): Observable<T[]> {
    const cur = sig();
    if (!force && cur.loadedAt && Date.now() - cur.loadedAt < this.TTL) return of(cur.data);
    sig.set({ ...cur, loading: true });
    return loader().pipe(tap(data => sig.set({ data, loadedAt: Date.now(), loading: false })));
  }
}