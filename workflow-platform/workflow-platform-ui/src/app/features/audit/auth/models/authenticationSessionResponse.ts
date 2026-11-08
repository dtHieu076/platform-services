export interface AvailableOrganization {
    id: string;
    name: string;
    slug: string;
    role: string;
}

export interface AuthenticationSessionResponse {
    accessToken: string;
    accessTokenExpiresAt: string;
    userId: string;
    email: string;
    displayName: string;
    organizationId: string;
    organizationName: string;
    defaultEnvironmentId?: string;
    defaultEnvironmentName?: string;
    roles: string[];
    teamIds: string[];
    mustChangePassword: boolean;
    availableOrganizations: AvailableOrganization[];
}

export interface LogoutResponse {
    loggedOut: boolean;
}