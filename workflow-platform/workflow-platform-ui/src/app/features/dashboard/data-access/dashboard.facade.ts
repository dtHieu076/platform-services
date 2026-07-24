import { Injectable, inject } from "@angular/core";
import { DashboardService } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class DashboardFacade {
  private readonly api = inject(DashboardService);
  private readonly env = inject(EnvContextService);

  // US-053, BR-025: overview (running, incidents, throughput, top failing, sync lag)
  overview() { return this.api.dashboardOverview(this.env.current()); }
}