import { ApplicationError } from '../../../../core/http/http-error.util';
import { createActionGroup, emptyProps, props } from '@ngrx/store'; import { WorkerResponse } from '../../models/index';
import { WorkerListFilter } from '../types/worker-list.state';

export const WorkerListActions = createActionGroup({
    source: 'WorkerList',
    events: {
        // Load workers
        'Load Workers': props<{ filter: WorkerListFilter }>(),
        'Load Workers Success': props<{ workers: WorkerResponse[] }>(),
        'Load Workers Failure': props<{ error: ApplicationError }>(),

        // Local filter management
        'Set Filter': props<{ filter: Partial<WorkerListFilter> }>(),
        'Clear Filter': emptyProps(),

        // Auto-refresh
        'Toggle Auto Refresh': props<{ enabled: boolean }>(),

        // Cleanup
        'Reset': emptyProps(),
    },
});
