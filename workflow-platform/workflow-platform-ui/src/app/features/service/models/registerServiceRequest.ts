export interface RegisterServiceRequest { 
    name?: string;
    displayName?: string;
    description?: string;
    ownerTeamId?: string;
    communicationMode?: string;
    kafkaCommandTopic?: string;
    kafkaResultTopic?: string;
    maxConcurrentTasks?: number;
    maxTasksPerSecond?: number;
}

