export interface CredentialResponse { 
    credentialId: string;
    credentialType?: string;
    clientId?: string;
    clientSecret?: string;
    expiresAt?: string;
    issuedAt?: string;
    warning?: string;
}

