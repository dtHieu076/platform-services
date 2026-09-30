import {
    inject,
    Injectable,
} from '@angular/core';

import {
    TypedHttpClient,
} from '../../../core/http/typed-http-client.service';

import {
    ApiResponse,
} from '../../../share/contracts/http';

import {
    UpdateTeamRequest,
    TeamResponse,
} from '../models';

import {
    CreateTeamRequest,
    ListTeamsRequest,
    TeamDetailResponse,
    TeamListResponse,
} from '../team/contracts';

@Injectable({
    providedIn: 'root',
})
export class TeamService {

    private readonly http =
        inject(TypedHttpClient);

    private readonly root =
        '/api/v1/teams';

    teamCreate(
        request: CreateTeamRequest,
        ..._: unknown[]
    ) {
        return this.http.postJson<
            ApiResponse<TeamDetailResponse>,
            CreateTeamRequest
        >(
            this.root,
            request,
        );
    }

    teamDelete(
        id: string,
        ..._: unknown[]
    ) {
        return this.http.deleteJson<
            ApiResponse<object>
        >(
            `${this.root}/${encodeURIComponent(id)}`,
        );
    }

    teamGetById(
        id: string,
        ..._: unknown[]
    ) {
        return this.http.getJson<
            ApiResponse<TeamResponse>
        >(
            `${this.root}/${encodeURIComponent(id)}`,
        );
    }

    teamList(
        request: ListTeamsRequest,
    ) {
        return this.http.getJson<
            TeamListResponse
        >(
            this.root,
            {
                params: {
                    page: request.page,
                    pageSize: request.pageSize,
                    search: request.search,
                    status: request.status,
                    sortBy: request.sortBy,
                    sortDir: request.sortDir,
                },
            },
        );
    }

    teamUpdate(
        id: string,
        request: UpdateTeamRequest,
        ..._: unknown[]
    ) {
        return this.http.putJson<
            ApiResponse<TeamResponse>,
            UpdateTeamRequest
        >(
            `${this.root}/${encodeURIComponent(id)}`,
            request,
        );
    }
}