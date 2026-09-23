import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { UpdateTopicConfigRequest, TopicResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class TopicService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/topics';

  list(page = 1, pageSize = 20, search?: string, ownerTeamId?: string) {
    return this.http.getJson<PageResponse<TopicResponse>>(this.root, { environment: this.env.current(), params: { page, pageSize, search, ownerTeamId } });
  }

  updateConfig(id: string, body: UpdateTopicConfigRequest) {
    return this.http.putJson<ApiResponse<TopicResponse>, UpdateTopicConfigRequest>(`${this.root}/${encodeURIComponent(id)}/config`, body, { environment: this.env.current() });
  }
}
