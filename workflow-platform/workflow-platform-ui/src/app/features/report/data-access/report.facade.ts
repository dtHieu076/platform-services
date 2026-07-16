import { Injectable, inject } from "@angular/core";
import { ReportService, ExportReportRequest } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class ReportFacade {
  private readonly api = inject(ReportService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-054: process performance trend
  processPerformance(processDefinitionId?: string, from?: string, to?: string) {
    return this.api.reportProcessPerformance(this.e(), processDefinitionId, from, to);
  }

  // US-055: service performance comparison
  servicePerformance(from?: string, to?: string) {
    return this.api.reportServicePerformance(this.e(), from, to);
  }

  // US-058: export report (background job if >10k rows)
  export(request: ExportReportRequest) { return this.api.reportExport(this.e(), request); }

  // TODO backend: URL to download the finished report file
}