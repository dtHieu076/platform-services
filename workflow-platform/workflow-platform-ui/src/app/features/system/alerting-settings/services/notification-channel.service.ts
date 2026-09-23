import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { CreateNotificationChannelRequest, NotificationChannelResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../../share/contracts/http';
@Injectable({ providedIn: 'root' })
export class NotificationChannelService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/notification-channels';
  private options() { return { environment: this.env.current() }; }

  list(page = 1, pageSize = 20) {
    return this.http.getJson<PageResponse<NotificationChannelResponse>>(this.root, {
      ...this.options(), params: { page, pageSize },
    });
  }
  create(request: CreateNotificationChannelRequest) {
    return this.http.postJson<ApiResponse<NotificationChannelResponse>, CreateNotificationChannelRequest>(this.root, request, this.options());
  }
  test(id: string) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>>(`${this.root}/${encodeURIComponent(id)}/test`, {}, this.options());
  }
}
