import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { BulkRetryIncidentRequest, IncidentQuery, ResolveIncidentRequest, RetryIncidentRequest, IncidentDetailResponse, IncidentListItemResponse } from '../models/incident.models';

@Injectable({ providedIn: 'root' })
export class IncidentService {
    private readonly http = inject(TypedHttpClient);
    private readonly env = inject(EnvContextService);
    private readonly path = '/api/v1/incidents';

    private opts(params?: Record<string, string | number | boolean | undefined>) {
        return { environment: this.env.current(), params };
    }

    list(q: IncidentQuery = {}) {
        return this.http.getJson<PageResponse<IncidentListItemResponse>>(
            this.path,
            this.opts({
                page: q.page ?? 1,
                pageSize: q.pageSize ?? 20,
                status: q.status,
                processDefinitionId: q.processDefinitionId,
                topicId: q.topicId,
                incidentType: q.incidentType,
                createdAfter: q.createdAfter,
                createdBefore: q.createdBefore,
                sortBy: q.sortBy,
                sortDir: q.sortDir,
            })
        );
    }

    getById(id: string) {
        return this.http.getJson<ApiResponse<IncidentDetailResponse>>(
            `${this.path}/${encodeURIComponent(id)}`,
            this.opts()
        );
    }

    retry(id: string, body: RetryIncidentRequest = {}) {
        return this.http.postJson<ApiResponse<Record<string, object>>, RetryIncidentRequest>(
            `${this.path}/${encodeURIComponent(id)}/retry`,
            body,
            this.opts()
        );
    }

    resolve(id: string, body: ResolveIncidentRequest) {
        return this.http.postJson<ApiResponse<IncidentDetailResponse>, ResolveIncidentRequest>(
            `${this.path}/${encodeURIComponent(id)}/resolve`,
            body,
            this.opts()
        );
    }

    bulkRetry(body: BulkRetryIncidentRequest) {
        return this.http.postJson<ApiResponse<Record<string, object>>, BulkRetryIncidentRequest>(
            `${this.path}/bulk-retry`,
            body,
            this.opts()
        );
    }

    addComment(id: string, content: string) {
        return this.http.postJson<ApiResponse<IncidentDetailResponse>, { content: string }>(
            `${this.path}/${encodeURIComponent(id)}/comments`,
            { content },
            this.opts()
        );
    }

    deleteComment(id: string, commentId: string) {
        return this.http.deleteJson<ApiResponse<object>>(
            `${this.path}/${encodeURIComponent(id)}/comments/${encodeURIComponent(commentId)}`,
            this.opts()
        );
    }
}
