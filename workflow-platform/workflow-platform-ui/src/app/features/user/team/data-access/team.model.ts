/**
 * Domain model cá»§a Team â€” camelCase, Ä‘á»™c láº­p vá»›i API response.
 */
export interface Team {
  id: string;
  name: string;
  displayName: string;
  description?: string;
  createdAt?: string;
}

export interface CreateTeamDto {
  name: string;
  displayName: string;
  description?: string;
}

export interface UpdateTeamDto {
  displayName: string;
  description?: string;
}

export interface TeamFilter {
  page?: number;
  pageSize?: number;
  search?: string;
}