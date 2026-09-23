import { Injectable, inject } from "@angular/core"; import { UserService } from '../../services/user.service';
import { CreateUserRequest, UpdateRolesRequest, UpdateTeamScopesRequest, UpdateUserRequest } from '../../models/index';

export interface UserFilter {
  page?: number; pageSize?: number; search?: string; teamId?: string;
}

@Injectable({ providedIn: "root" })
export class UserFacade {
  private readonly api = inject(UserService);

  // US-048: list users
  list(f: UserFilter = {}) {
    return this.api.userList(f.page ?? 1, f.pageSize ?? 20, f.search, f.teamId);
  }

  // US-048: user detail
  getById(id: string) { return this.api.userGetById(id); }

  // US-048: create user
  create(request: CreateUserRequest) { return this.api.userCreate(request); }

  // US-048: update profile
  update(id: string, request: UpdateUserRequest) { return this.api.userUpdate(id, request); }

  // US-048: disable = update with disabled=true
  disable(id: string) { return this.api.userUpdate(id, { disabled: true }); }
  enable(id: string) { return this.api.userUpdate(id, { disabled: false }); }

  // US-048: soft delete
  delete(id: string) { return this.api.userDelete(id); }

  // US-049: RBAC roles
  updateRoles(id: string, roles: string[]) {
    return this.api.userUpdateRoles(id, { roles } as UpdateRolesRequest);
  }

  // US-050: team scopes
  updateTeamScopes(id: string, teamIds: string[]) {
    return this.api.userUpdateTeamScopes(id, { teamIds } as UpdateTeamScopesRequest);
  }

  // TODO backend: GET /users/me - current profile (avoid JWT decode hack)
  // TODO backend: POST /users/me/change-password
  // TODO backend: POST /users/{id}/reset-password (admin)
}