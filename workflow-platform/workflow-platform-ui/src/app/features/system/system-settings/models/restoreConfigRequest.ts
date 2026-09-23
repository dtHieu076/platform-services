export interface RestoreConfigRequest { 
    config?: { [key: string]: object; };
    dryRun?: boolean;
    reason?: string;
}

