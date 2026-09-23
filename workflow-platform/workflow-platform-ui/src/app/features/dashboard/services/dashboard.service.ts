import { ApiResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { DashboardOverviewResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);

  overview() {
    return this.http.getJson<ApiResponse<DashboardOverviewResponse>>(
      '/api/v1/dashboard/overview',
      { environment: this.env.current() },
    );
  }
}
