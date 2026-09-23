import { ApiResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { WorkerResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class WorkerService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  workerList(environment?: string, serviceId?: string, topic?: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<Array<WorkerResponse>>>('/api/v1/workers', {
      environment: environment || this.env.current(), params: { serviceId, topic },
    });
  }
  list(filter?: { serviceId?: string; topic?: string; environment?: string }) {
    return this.workerList(filter?.environment, filter?.serviceId, filter?.topic);
  }
  listByService(serviceId: string) { return this.list({ serviceId }); }
}
