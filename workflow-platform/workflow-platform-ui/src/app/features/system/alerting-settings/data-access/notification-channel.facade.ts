import { Injectable, inject } from "@angular/core";
import { NotificationChannelService, CreateNotificationChannelRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class NotificationChannelFacade {
  private readonly api = inject(NotificationChannelService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-057: list channels (email, slack, webhook)
  list(page = 1, pageSize = 20) { return this.api.notificationChannelList(this.e(), page, pageSize); }

  // US-057: create channel
  create(request: CreateNotificationChannelRequest) {
    return this.api.notificationChannelCreate(this.e(), request);
  }

  // US-057: send test notification
  test(id: string) { return this.api.notificationChannelTest(this.e(), id); }

  // TODO backend: PUT /notification-channels/{id} - update
  // TODO backend: DELETE /notification-channels/{id} - remove
}