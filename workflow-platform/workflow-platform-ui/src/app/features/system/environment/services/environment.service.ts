import { ApiResponse } from '../../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { CreateEnvironmentRequest, EnvironmentResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class EnvironmentService {
  private readonly http = inject(TypedHttpClient);
  private readonly context = inject(EnvContextService);
  private readonly root = '/api/v1/environments';

  list() {
    return this.http.getJson<ApiResponse<Array<EnvironmentResponse>>>(this.root);
  }

  create(request: CreateEnvironmentRequest) {
    return this.http.postJson<ApiResponse<EnvironmentResponse>, CreateEnvironmentRequest>(
      this.root,
      request,
    );
  }

  switchEnvironment(environment: string): void {
    this.context.set(environment);
  }

  currentEnvironment(): string {
    return this.context.current();
  }
}
