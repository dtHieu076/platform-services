import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { CreateAlertRuleRequest, AlertRuleResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class AlertRuleService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/alert-rules';
  private options() { return { environment: this.env.current() }; }

  list(page = 1, pageSize = 20) {
    return this.http.getJson<PageResponse<AlertRuleResponse>>(this.root, {
      ...this.options(), params: { page, pageSize },
    });
  }
  create(request: CreateAlertRuleRequest) {
    return this.http.postJson<ApiResponse<AlertRuleResponse>, CreateAlertRuleRequest>(this.root, request, this.options());
  }
  update(id: string, request: CreateAlertRuleRequest) {
    return this.http.putJson<ApiResponse<AlertRuleResponse>, CreateAlertRuleRequest>(`${this.root}/${encodeURIComponent(id)}`, request, this.options());
  }
  delete(id: string) {
    return this.http.deleteJson<ApiResponse<object>>(`${this.root}/${encodeURIComponent(id)}`, this.options());
  }
}
