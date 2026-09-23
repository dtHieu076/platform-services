import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { ExportConfigRequest, RestoreConfigRequest, UpdateSystemConfigRequest, ExportConfigResponse, SystemConfigResponse } from '../models';
import { ApiResponse } from '../../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class SystemConfigService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/system/configs';

  update(request: UpdateSystemConfigRequest) {
    return this.http.putJson<ApiResponse<SystemConfigResponse>, UpdateSystemConfigRequest>(
      this.root,
      request,
      { environment: this.env.current() },
    );
  }

  export(request: ExportConfigRequest = {}) {
    return this.http.postJson<ApiResponse<ExportConfigResponse>, ExportConfigRequest>(
      `${this.root}/export`,
      request,
      { environment: this.env.current() },
    );
  }

  restore(request: RestoreConfigRequest) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>, RestoreConfigRequest>(
      `${this.root}/restore`,
      request,
      { environment: this.env.current() },
    );
  }
}
