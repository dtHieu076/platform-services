export interface PaginationParams {
  page: number;
  pageSize: number;
}

export interface PaginatedResponse<T> {
  items: T[];
  page: number;
  pageSize: number;
  totalItems: number;
}

export interface ApiResponse<T> {
  data: T;
  errorCode?: string;
  message?: string;
  details?: Record<string, unknown>;
}

export interface DateRangeFilter {
  from?: string;
  to?: string;
}

export type LoadingState = 'idle' | 'loading' | 'success' | 'error';
