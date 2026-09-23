import { Pagination } from './pagination';
import { ResponseMeta } from './response-meta';

export interface PageResponse<T> {
  success?: boolean;
  data?: T[];
  pagination?: Pagination;
  meta?: ResponseMeta;
}
