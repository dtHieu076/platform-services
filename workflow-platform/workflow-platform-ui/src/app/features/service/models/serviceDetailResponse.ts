import { PermittedTopic } from './permittedTopic';
import { Stats } from './stats';
import { CredentialResponse } from './credentialResponse';


export interface ServiceDetailResponse { 
    id?: string;
    name?: string;
    displayName?: string;
    status?: string;
    connectionStatus?: string;
    communicationMode?: string;
    maxConcurrentTasks?: number;
    maxTasksPerSecond?: number;
    activeJobsCount?: number;
    permittedTopics?: Array<PermittedTopic>;
    credentials?: Array<CredentialResponse>;
    stats?: Stats;
}

