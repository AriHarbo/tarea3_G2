/** RFC 9457 problem detail returned by the backend for every failed request. */
export interface ApiProblem {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  code?: string;
  traceId?: string;
  errors?: Record<string, string[]>;
}

/** Standard page envelope used by every listing endpoint. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type SortDirection = 'ASC' | 'DESC';

/** Query parameters shared by the listing endpoints. */
export interface PageQuery {
  page?: number;
  size?: number;
  sort?: string;
  direction?: SortDirection;
  search?: string;
  includeDeleted?: boolean;
}

/** Payload of the session endpoint: identity and permissions decoded from the token. */
export interface SessionResponse {
  user: {
    id: string;
    username: string;
    displayName: string;
  };
  company: {
    id: string;
    code: string;
    name: string;
  };
  permissions: string[];
}
