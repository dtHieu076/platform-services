import { Injectable, inject } from "@angular/core";
import { WebhookService, CreateWebhookRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class WebhookFacade {
  private readonly api = inject(WebhookService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-068: list subscriptions
  list(page = 1, pageSize = 20) { return this.api.webhookList(this.e(), page, pageSize); }

  // US-068: register webhook
  create(request: CreateWebhookRequest) { return this.api.webhookCreate(this.e(), request); }

  // US-068: unsubscribe
  delete(id: string) { return this.api.webhookDelete(this.e(), id); }

  // TODO backend: PUT /webhooks/{id} - update URL/events
  // TODO backend: POST /webhooks/{id}/regenerate-secret - rotate HMAC secret
  // TODO backend: GET /webhooks/{id}/delivery-logs - debug delivery history
  // TODO backend: POST /webhooks/{id}/test - send test event
  // TODO backend: GET /webhooks/event-types - enum of subscribable events
}