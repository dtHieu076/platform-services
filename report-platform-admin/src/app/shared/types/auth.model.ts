export type AdminRole = 'SUPER_ADMIN' | 'OPERATOR';

export interface AdminUser {
  id: string;
  username: string;
  role: AdminRole;
  status: 'ACTIVE' | 'DISABLED';
  createdAt: string;
}

export interface LoginResponse {
  accessToken: string;
  expiresIn: number;
  adminUser: AdminUser;
}
