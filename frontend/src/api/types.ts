
/** RFC 9457 problem detail returned by the backend. */
export interface ApiProblem {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  code?: string;
  traceId?: string;
  errors?: Record<string, string[]>;
}

/** Standard page envelope used by frontend components. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Page envelope returned by the implemented backend masters. */
export interface BackendPageResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
}

export type SortDirection = 'ASC' | 'DESC';

export type RecordStatus = 'ACTIVE' | 'INACTIVE' | 'ALL';

/** Query parameters shared by listing endpoints. */
export interface PageQuery {
  page?: number;
  size?: number;
  sort?: string;
  direction?: SortDirection;
  search?: string;
  status?: RecordStatus | 'MAINTENANCE';
  establishmentId?: string;
  includeDeleted?: boolean;
}

/** Authenticated session returned by the backend. */
export interface SessionResponse {
  user: string;
  username: string;
  modules: string[];
  permissions: string[];
}
