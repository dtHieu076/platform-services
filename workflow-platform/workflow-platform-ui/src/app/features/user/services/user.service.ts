import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { CreateUserRequest, UpdateRolesRequest, UpdateTeamScopesRequest, UpdateUserRequest, UserResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/users';
  userCreate(request: CreateUserRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<UserResponse>, CreateUserRequest>(this.root, request);
  }
  userDelete(id: string, ..._: unknown[]) {
    return this.http.deleteJson<ApiResponse<object>>(`${this.root}/${encodeURIComponent(id)}`);
  }
  userGetById(id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<UserResponse>>(`${this.root}/${encodeURIComponent(id)}`);
  }
  userList(page?: number, pageSize?: number, search?: string, teamId?: string, ..._: unknown[]) {
    return this.http.getJson<PageResponse<UserResponse>>(this.root, { params: { page, pageSize, search, teamId } });
  }
  userUpdate(id: string, request: UpdateUserRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<UserResponse>, UpdateUserRequest>(`${this.root}/${encodeURIComponent(id)}`, request);
  }
  userUpdateRoles(id: string, request: UpdateRolesRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<UserResponse>, UpdateRolesRequest>(`${this.root}/${encodeURIComponent(id)}/roles`, request);
  }
  userUpdateTeamScopes(id: string, request: UpdateTeamScopesRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<UserResponse>, UpdateTeamScopesRequest>(`${this.root}/${encodeURIComponent(id)}/team-scopes`, request);
  }
}
