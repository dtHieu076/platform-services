import { Injectable, inject, signal, computed } from "@angular/core"; import { Observable, tap, map, catchError, throwError, finalize } from "rxjs"; import { TeamService } from '../../services/team.service';
import { Team, CreateTeamDto, UpdateTeamDto, TeamFilter } from "./team.model";
import { TeamMapper } from "./team.mapper";
import { SharedCacheService } from "../../../../core/cache/shared-cache.service";

/**
 * Facade duy nhất để component tương tác với Team API.
 * - Tên method có ý nghĩa (không phải list3, create2...)
 * - State bằng signal (không NgRx)
 * - Auto invalidate shared cache khi CUD
 */
@Injectable({ providedIn: "root" })
export class TeamFacade {
  private readonly api = inject(TeamService);
  private readonly cache = inject(SharedCacheService);

  private readonly _teams = signal<Team[]>([]);
  private readonly _currentTeam = signal<Team | null>(null);
  private readonly _loading = signal(false);
  private readonly _saving = signal(false);
  private readonly _error = signal<any | null>(null);

  readonly teams = this._teams.asReadonly();
  readonly currentTeam = this._currentTeam.asReadonly();
  readonly loading = this._loading.asReadonly();
  readonly saving = this._saving.asReadonly();
  readonly error = this._error.asReadonly();
  readonly isEmpty = computed(() => !this._loading() && this._teams().length === 0);

  loadTeams(filter: TeamFilter = {}): Observable<Team[]> {
    this._loading.set(true);
    this._error.set(null);
    return this.api.teamList(filter.page ?? 1, filter.pageSize ?? 100, filter.search).pipe(
      map(res => TeamMapper.toDomainList(res.data)),
      tap(list => this._teams.set(list)),
      catchError(err => {
        this._error.set(err);
        return throwError(() => err);
      }),
      finalize(() => this._loading.set(false))
    );
  }

  loadTeamById(id: string): Observable<Team | null> {
    this._loading.set(true);
    this._error.set(null);
    return this.api.teamGetById(id).pipe(
      map(res => TeamMapper.toDomain(res.data)),
      tap(team => this._currentTeam.set(team)),
      catchError(err => {
        this._error.set(err);
        return throwError(() => err);
      }),
      finalize(() => this._loading.set(false))
    );
  }

  createTeam(dto: CreateTeamDto): Observable<Team | null> {
    this._saving.set(true);
    return this.api.teamCreate(TeamMapper.toCreateRequest(dto)).pipe(
      map(res => TeamMapper.toDomain(res.data)),
      tap(team => {
        if (team) this._teams.update(list => [team, ...list]);
        this.cache.invalidateTeams();
      }),
      finalize(() => this._saving.set(false))
    );
  }

  updateTeam(id: string, dto: UpdateTeamDto): Observable<Team | null> {
    this._saving.set(true);
    return this.api.teamUpdate(id, TeamMapper.toUpdateRequest(dto)).pipe(
      map(res => TeamMapper.toDomain(res.data)),
      tap(team => {
        if (team) {
          this._teams.update(list => list.map(t => (t.id === id ? team : t)));
          if (this._currentTeam()?.id === id) this._currentTeam.set(team);
        }
        this.cache.invalidateTeams();
      }),
      finalize(() => this._saving.set(false))
    );
  }

  deleteTeam(id: string): Observable<void> {
    this._saving.set(true);
    return this.api.teamDelete(id).pipe(
      map(() => void 0),
      tap(() => {
        this._teams.update(list => list.filter(t => t.id !== id));
        if (this._currentTeam()?.id === id) this._currentTeam.set(null);
        this.cache.invalidateTeams();
      }),
      finalize(() => this._saving.set(false))
    );
  }

  clearCurrent(): void {
    this._currentTeam.set(null);
  }
}