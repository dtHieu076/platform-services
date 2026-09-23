import { Filter } from './filter';


export interface BulkTerminateProcessInstanceRequest { 
    filter?: Filter;
    reason: string;
    confirm: boolean;
    notifyActiveWorkers?: boolean;
}

