import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { BackgroundJobResponse } from '../models';
import { ApiResponse } from '../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class BackgroundJobService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/background-jobs';

  getById(id: string) {
    return this.http.getJson<ApiResponse<BackgroundJobResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
    );
  }

  cancel(id: string) {
    return this.http.postJson<ApiResponse<object>>(
      `${this.root}/${encodeURIComponent(id)}/cancel`,
      {},
    );
  }

  downloadJobLog(id: string) {
    return this.http.getJson<object>(
      `${this.root}/${encodeURIComponent(id)}/log.csv`,
    );
  }

}
