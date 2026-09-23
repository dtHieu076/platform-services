export interface CreateNotificationChannelRequest { 
    name?: string;
    type?: string;
    config?: { [key: string]: object; };
}

