export interface SessionUser {
    readonly userId: string;
    readonly email: string;
    readonly displayName: string;
    readonly organizationId: string;
    readonly organizationName: string;
    readonly roles: readonly string[];
    readonly teamIds: readonly string[];
    readonly mustChangePassword: boolean;
}

export interface AvailableOrganization {
    readonly id: string;
    readonly name: string;
    readonly slug: string;
    readonly role: string;
}

export interface SessionSnapshot {
    readonly accessToken: string;
    readonly accessTokenExpiresAt: string;
    readonly currentUser: SessionUser;
    readonly availableOrganizations: readonly AvailableOrganization[];
    readonly defaultEnvironmentName?: string;
}