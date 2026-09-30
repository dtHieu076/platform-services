export interface CreateTeamRequest {
    name?: string;
    displayName: string;
    description?: string | null;
}

export interface TeamOwnershipSummaryResponse {
    teamId: string;
    processCount: number;
    serviceCount: number;
    topicCount: number;
    deletionBlocked: boolean;
}

export interface TeamDetailResponse {
    id: string;
    name: string;
    displayName: string;
    description: string | null;
    ownership: TeamOwnershipSummaryResponse;
    deleted: boolean;
    createdAt: string;
    updatedAt: string;
}