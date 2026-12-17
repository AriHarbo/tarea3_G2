import type {
  ApiProblem,
  PageQuery,
  PageResponse,
  BackendPageResponse,
  SessionResponse,
} from './types';

const TOKEN_STORAGE_KEY = 'asc.token';

/** Error raised by the API layer. Controllers and forms switch on {@link code}, not on the message. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly traceId?: string;
  readonly errors?: Record<string, string[]>;

  constructor(problem: ApiProblem) {
    super(problem.detail || problem.title || `HTTP ${problem.status}`);
    this.name = 'ApiError';
    this.status = problem.status;
    this.code = problem.code || 'INTERNAL_ERROR';
    this.traceId = problem.traceId;
    this.errors = problem.errors;
  }
}

/** Test token of Tarea 3. There is no login: the token comes from .env.tokens or the browser storage. */
export function getToken(): string {
  const stored = window.localStorage.getItem(TOKEN_STORAGE_KEY);
  const fromEnv = import.meta.env.VITE_API_TOKEN as string | undefined;
  return (stored || fromEnv || '').trim();
}

export function setToken(token: string): void {
  if (token) {
    window.localStorage.setItem(TOKEN_STORAGE_KEY, token.trim());
  } else {
    window.localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

async function parseError(response: Response): Promise<ApiError> {
  let problem: ApiProblem = {
    status: response.status,
    title: response.statusText,
  };
  try {
    const data = (await response.json()) as Partial<ApiProblem>;
    problem = { ...problem, ...data, status: data.status ?? response.status };
  } catch {
    // Non-JSON error body
  }
  return new ApiError(problem);
}

/** Single low-level request helper: adds the bearer token, traces the call and maps errors. */
export async function request<T>(
  path: string,
  options: {
    method?: string;
    body?: unknown;
    token?: string | null;
  } = {},
): Promise<T> {
  const headers: Record<string, string> = {
    Accept: 'application/json',
  };
  const token = options.token !== undefined ? options.token : getToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  const response = await fetch(path, {
    method: options.method ?? 'GET',
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  });

  if (!response.ok) {
    throw await parseError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}


function toQueryString(query: PageQuery = {}): string {
  const params = new URLSearchParams();

  if (query.page != null) {
    params.set('page', String(query.page));
  }

  if (query.size != null) {
    params.set('size', String(query.size));
  }

  if (query.sort) {
    params.set('sortBy', query.sort);
  }

  if (query.direction) {
    params.set('direction', query.direction);
  }

  if (query.search) {
    params.set('search', query.search);
  }

  if (query.status) {
    params.set('status', query.status);
  }

  if (query.establishmentId) {
    params.set('establishmentId', query.establishmentId);
  }

  const qs = params.toString();

  return qs ? `?${qs}` : '';
}


/** Reusable REST client for the six CRUD resources of Tarea 3. */
export function createResourceClient<T>(basePath: string) {



  return {

    async list(query?: PageQuery): Promise<PageResponse<T>> {
      const response = await request<
          BackendPageResponse<T> | PageResponse<T>
      >(`${basePath}${toQueryString(query)}`);

      if ('items' in response) {
        return {
          content: response.items,
          page: response.page,
          size: response.size,
          totalElements: response.total,
          totalPages: response.totalPages,
        };
      }

      return response;
    },
    get(id: string | number): Promise<T> {
      return request<T>(`${basePath}/${id}`);
    },
    create(body: unknown): Promise<T> {
      return request<T>(basePath, { method: 'POST', body });
    },
    update(id: string | number, body: unknown): Promise<T> {
      return request<T>(`${basePath}/${id}`, { method: 'PUT', body });
    },
    remove(id: string | number): Promise<void> {
      return request<void>(`${basePath}/${id}`, { method: 'DELETE' });
    },
    /** Activate / inactivate or any other state transition exposed as PATCH. */
    patch(id: string | number, body: unknown): Promise<T> {
      return request<T>(`${basePath}/${id}`, { method: 'PATCH', body });
    },
    changeStatus(id: string | number, isActive: boolean): Promise<T> {
      return request<T>(`${basePath}/${id}/status`, {
        method: 'PATCH',
        body: { isActive },
      });
    },
  };



}

export function fetchSession(): Promise<SessionResponse> {
  return request<SessionResponse>('/api/v1/session');
}
