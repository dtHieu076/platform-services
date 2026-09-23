export interface UpdateServiceRequest { 
    displayName?: string;
    description?: string;
    communicationMode?: string;
    kafkaCommandTopic?: string;
    kafkaResultTopic?: string;
    maxConcurrentTasks?: number;
    maxTasksPerSecond?: number;
}

