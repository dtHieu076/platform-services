import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { CreateTeamRequest, UpdateTeamRequest, TeamResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class TeamService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/teams';
  teamCreate(request: CreateTeamRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<TeamResponse>, CreateTeamRequest>(this.root, request);
  }
  teamDelete(id: string, ..._: unknown[]) {
    return this.http.deleteJson<ApiResponse<object>>(`${this.root}/${encodeURIComponent(id)}`);
  }
  teamGetById(id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<TeamResponse>>(`${this.root}/${encodeURIComponent(id)}`);
  }
  teamList(page?: number, pageSize?: number, search?: string, ..._: unknown[]) {
    return this.http.getJson<PageResponse<TeamResponse>>(this.root, { params: { page, pageSize, search } });
  }
  teamUpdate(id: string, request: UpdateTeamRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<TeamResponse>, UpdateTeamRequest>(`${this.root}/${encodeURIComponent(id)}`, request);
  }
}
