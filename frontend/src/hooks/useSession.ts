
import { useEffect, useState } from 'react';
import { fetchSession, ApiError } from '../api/apiClient';
import type { SessionResponse } from '../api/types';

interface SessionState {
  session: SessionResponse | null;
  loading: boolean;
  isFallback: boolean;
  error: string | null;
}

/** Loads the authenticated session from the backend. */
export function useSession(): SessionState {
  const [state, setState] = useState<SessionState>({
    session: null,
    loading: true,
    isFallback: false,
    error: null,
  });

  useEffect(() => {
    let active = true;

    fetchSession()
        .then((session) => {
          if (active) {
            setState({
              session,
              loading: false,
              isFallback: false,
              error: null,
            });
          }
        })
        .catch((error: unknown) => {
          if (active) {
            setState({
              session: null,
              loading: false,
              isFallback: false,
              error:
                  error instanceof ApiError
                      ? error.message
                      : 'No se pudo conectar con el servidor.',
            });
          }
        });

    return () => {
      active = false;
    };
  }, []);

  return state;
}
