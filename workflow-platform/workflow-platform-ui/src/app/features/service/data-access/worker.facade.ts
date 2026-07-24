import { Injectable, inject } from '@angular/core';
import { WorkerService } from '../../../core/api';
import { EnvContextService } from '../../../core/context/env-context.service';

@Injectable({ providedIn: 'root' })
export class WorkerFacade {
    private readonly api = inject(WorkerService);
    private readonly env = inject(EnvContextService);

    private e(): string {
        return this.env.current();
    }

    list(filter?: {
        serviceId?: string;
        topic?: string;
        environment?: string;
    }) {
        return this.api.workerList(
            this.e(),
            filter?.serviceId,
            filter?.topic
        );
    }

    listByService(serviceId: string) {
        return this.list({ serviceId });
    }
}