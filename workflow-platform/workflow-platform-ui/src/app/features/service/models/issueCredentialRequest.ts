export interface IssueCredentialRequest { 
    credentialType?: string;
    expiresInDays?: number;
    revokeExisting?: boolean;
}

