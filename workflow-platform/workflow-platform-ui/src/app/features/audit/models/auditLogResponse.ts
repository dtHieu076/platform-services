export interface AuditLogResponse { 
    id?: string;
    actorType?: string;
    actorUserId?: string;
    actorName?: string;
    action?: string;
    resourceType?: string;
    resourceId?: string;
    resourceName?: string;
    beforeState?: { [key: string]: object; };
    afterState?: { [key: string]: object; };
    reason?: string;
    ipAddress?: string;
    createdAt?: string;
}

