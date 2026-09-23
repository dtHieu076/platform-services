export interface MigratePreflightResponse { 
    compatible?: boolean;
    unmappedElements?: Array<string>;
}

