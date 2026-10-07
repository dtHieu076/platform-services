export interface AuthenticationSessionResponse {
  accessToken: string;
  accessTokenExpiresAt: string;
  userId: string;
  email: string;
  displayName: string;
  roles: string[];
  teamIds: string[];
  mustChangePassword: boolean;
}

export interface LogoutResponse {
  loggedOut: boolean;
}