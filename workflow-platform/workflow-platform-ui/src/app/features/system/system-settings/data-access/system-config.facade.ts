import { Injectable, inject } from "@angular/core";
import {
  SystemConfigService, ExportConfigRequest, RestoreConfigRequest, UpdateSystemConfigRequest
} from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class SystemConfigFacade {
  private readonly api = inject(SystemConfigService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-041/42/43: update config (test connection then save)
  update(request: UpdateSystemConfigRequest) {
    return this.api.systemConfigUpdate(this.e(), request);
  }

  // US-045: export backup (with/without secrets)
  export(request?: ExportConfigRequest) {
    return this.api.systemConfigExport(this.e(), request);
  }

  // US-046: restore from backup (dry-run supported)
  restore(request: RestoreConfigRequest) {
    return this.api.systemConfigRestore(this.e(), request);
  }

  // TODO backend: GET /system/configs?group=X - read current config (masked secrets)
  // TODO backend: POST /system/configs/test-connection - independent test button
}