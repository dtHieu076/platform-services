import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { CreateWebhookRequest, WebhookResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../../share/contracts/http';
import { WebhookFilter } from '../types/webhook-list.interface';
@Injectable({ providedIn: 'root' })
export class WebhookService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/webhooks';
  private options() { return { environment: this.env.current() }; }
  list(filter: WebhookFilter = {}) {
    return this.http.getJson<PageResponse<WebhookResponse>>(this.root, {
      ...this.options(),
      params: {
        page: filter.page ?? 1,
        pageSize: filter.pageSize ?? 20,
      },
    });
  }
  create(request: CreateWebhookRequest) {
    return this.http.postJson<ApiResponse<WebhookResponse>, CreateWebhookRequest>(this.root, request, this.options());
  }
  delete(id: string) {
    return this.http.deleteJson<ApiResponse<object>>(`${this.root}/${encodeURIComponent(id)}`, this.options());
  }
}
