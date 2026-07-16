import { Injectable, inject } from "@angular/core";
import { BackgroundJobService } from "../../../core/api";

@Injectable({ providedIn: "root" })
export class BackgroundJobFacade {
  private readonly api = inject(BackgroundJobService);

  // poll async job status (migrate, bulk retry, export...)
  getById(id: string) { return this.api.backgroundJobGetById(id); }

  // TODO backend: GET /background-jobs?status=running - list all running jobs (admin)
  // TODO backend: POST /background-jobs/{id}/cancel - cancel a running job
}