import { Injectable, inject } from "@angular/core";
import { EnvironmentService, CreateEnvironmentRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class EnvironmentFacade {
  private readonly api = inject(EnvironmentService);
  private readonly ctx = inject(EnvContextService);

  // BR-030: list environments
  list() { return this.api.environmentList(); }

  // BR-030: create new env
  create(request: CreateEnvironmentRequest) { return this.api.environmentCreate(request); }

  // client-side: switch active env (persist to localStorage)
  switchEnvironment(env: string) { this.ctx.set(env); }
  currentEnv() { return this.ctx.current(); }

  // TODO backend: PUT /environments/{id} - update displayName/description
  // TODO backend: DELETE /environments/{id} - delete (guard: block production)
}