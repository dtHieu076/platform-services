import { ApiResponse, PageResponse } from '../../../share/contracts/http';

export interface IncidentListItemResponse {
    id?: string;
    zeebeIncidentKey?: number;
    processInstanceId?: string;
    processKey?: string;
    processName?: string;
    topicName?: string;
    elementName?: string;
    incidentType?: string;
    incidentMessage?: string;
    status?: string;
    retryAttempts?: number;
    lastRetryAt?: string;
    resolvedAt?: string;
    resolvedByName?: string;
    resolutionNote?: string;
    createdAt?: string;
}

export interface CommentItem {
    id?: string;
    comment?: string;
    commentedBy?: string;
    createdAt?: string;
}

export interface RelatedJob {
    jobId?: string;
    zeebeJobKey?: number;
    status?: string;
    retryRemaining?: number;
    errorMessage?: string;
    errorDetails?: string;
}

export interface IncidentDetailResponse {
    id?: string;
    zeebeIncidentKey?: number;
    processInstanceId?: string;
    processKey?: string;
    topicName?: string;
    elementInstanceKey?: number;
    elementId?: string;
    elementName?: string;
    incidentType?: string;
    incidentMessage?: string;
    status?: string;
    retryAttempts?: number;
    lastRetryAt?: string;
    resolvedAt?: string;
    resolvedByName?: string;
    resolutionNote?: string;
    comments?: CommentItem[];
    relatedJob?: RelatedJob;
    createdAt?: string;
}

export interface IncidentQuery {
    page?: number;
    pageSize?: number;
    status?: string;
    processDefinitionId?: string;
    topicId?: string;
    incidentType?: string;
    createdAfter?: string;
    createdBefore?: string;
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
}

export interface IncidentSelector {
    processDefinitionId?: string;
    topicId?: string;
    createdAfter?: string;
    createdBefore?: string;
    incidentType?: string;
}

export interface RetryIncidentRequest {
    note?: string;
}

export interface ResolveIncidentRequest {
    resolutionNote?: string;
}

export interface BulkRetryIncidentRequest {
    filters?: IncidentSelector;
    note?: string;
}

export interface BackgroundJobResponse {
    id?: string;
    jobType?: string;
    status?: string;
    matchedCount?: number;
    affectedCount?: number;
    failedCount?: number;
    progress?: number;
    errorMessage?: string;
    createdAt?: string;
    startedAt?: string;
    completedAt?: string;
    result?: Record<string, object>;
}
