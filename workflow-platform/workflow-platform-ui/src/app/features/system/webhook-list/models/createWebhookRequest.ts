export interface CreateWebhookRequest { 
    targetUrl?: string;
    eventTypes?: Array<string>;
    description?: string;
    scopeProcessDefinitionId?: string;
}

