export interface WebhookResponse { 
    id?: string;
    targetUrl?: string;
    eventTypes?: Array<string>;
    active?: boolean;
    createdAt?: string;
}

