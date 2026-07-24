import { Injectable, inject } from "@angular/core";
import { AlertRuleService, CreateAlertRuleRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class AlertRuleFacade {
  private readonly api = inject(AlertRuleService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-056: list alert rules
  list(page = 1, pageSize = 20) { return this.api.alertRuleList(this.e(), page, pageSize); }

  // US-056: create rule
  create(request: CreateAlertRuleRequest) { return this.api.alertRuleCreate(this.e(), request); }

  // US-056: update rule (or toggle enabled)
  update(id: string, request: CreateAlertRuleRequest) {
    return this.api.alertRuleUpdate(this.e(), id, request);
  }

  // US-056: delete rule
  delete(id: string) { return this.api.alertRuleDelete(this.e(), id); }

  // TODO backend: GET /alert-rules/{id}/notifications - fired alert history
}