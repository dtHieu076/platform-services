import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { map } from 'rxjs/operators';

import type {
  CatalogListFilter,
  CatalogMatchResult,
  CatalogSuggestion,
  ErrorCatalogEntry,
  MatchCondition,
} from '../models';
import { adaptCatalogSuggestion } from '../mappers/catalog-suggestion.adapter';

export type ErrorCatalogWritePayload = Omit<
  ErrorCatalogEntry,
  'id' | 'createdAt' | 'updatedAt' | 'approvedBy' | 'approvedAt'
>;

export interface TestMatchRequest {
  readonly entryId?: string;
  readonly failureId: string;
  readonly matchConditions?: readonly MatchCondition[];
}

@Injectable({ providedIn: 'root' })
export class ErrorCatalogService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/catalog';

  private opts(params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment: this.env.current(), params };
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/catalog
  list(filter: Partial<CatalogListFilter> = {}) {
    return this.http.getJson<PageResponse<ErrorCatalogEntry>>(
      this.root,
      this.opts({
        page: filter.page ?? 1,
        pageSize: filter.pageSize ?? 20,
        search: filter.search,
        scope: filter.scope,
        source: filter.source,
      }),
    );
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/catalog/{id}
  getById(id: string) {
    return this.http.getJson<ApiResponse<ErrorCatalogEntry>>(`${this.root}/${encodeURIComponent(id)}`, this.opts());
  }

  // ASSUMED-CONTRACT: POST /api/v1/selfhealing/catalog
  create(body: Partial<ErrorCatalogWritePayload>) {
    return this.http.postJson<ApiResponse<ErrorCatalogEntry>, Partial<ErrorCatalogWritePayload>>(
      this.root,
      body,
      this.opts(),
    );
  }

  // ASSUMED-CONTRACT: PUT /api/v1/selfhealing/catalog/{id}
  update(id: string, body: Partial<ErrorCatalogWritePayload>) {
    return this.http.putJson<ApiResponse<ErrorCatalogEntry>, Partial<ErrorCatalogWritePayload>>(
      `${this.root}/${encodeURIComponent(id)}`,
      body,
      this.opts(),
    );
  }

  // ASSUMED-CONTRACT: DELETE /api/v1/selfhealing/catalog/{id}
  delete(id: string) {
    return this.http.deleteJson<void>(`${this.root}/${encodeURIComponent(id)}`, this.opts());
  }

  // ASSUMED-CONTRACT: POST /api/v1/selfhealing/catalog/test-match
  testMatch(body: TestMatchRequest) {
    return this.http.postJson<ApiResponse<CatalogMatchResult>, TestMatchRequest>(
      `${this.root}/test-match`,
      body,
      this.opts(),
    );
  }

  listSuggestions() {
    return this.http.getJson<ApiResponse<unknown[]>>(`${this.root}/suggestions`, this.opts()).pipe(
      map((res) => ({
        ...res,
        data: Array.isArray(res.data)
          ? res.data.map(adaptCatalogSuggestion)
          : (undefined as CatalogSuggestion[] | undefined),
      })),
    );
  }

  approveSuggestion(id: string) {
    return this.http.postJson<ApiResponse<ErrorCatalogEntry>>(
      `${this.root}/${encodeURIComponent(id)}/approve-suggestion`,
      {},
      this.opts(),
    );
  }

  rejectSuggestion(id: string, reason?: string) {
    return this.http.postJson<ApiResponse<ErrorCatalogEntry>, { reason?: string }>(
      `${this.root}/${encodeURIComponent(id)}/reject-suggestion`,
      { reason },
      this.opts(),
    );
  }
}
