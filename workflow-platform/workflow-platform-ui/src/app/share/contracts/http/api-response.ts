import { ApiError } from './api-error';
import { ResponseMeta } from './response-meta';

export interface ApiResponse<T> {
  success?: boolean;
  data?: T;
  error?: ApiError;
  meta?: ResponseMeta;
}
