import { useEffect, useState } from 'react';
import { fetchSession } from '../api/apiClient';
import type { SessionResponse } from '../api/types';

/** Local fallback so the UI can be developed before the session endpoint exists. */
const DEMO_SESSION: SessionResponse = {
  user: { id: 'demo', username: 'desarrollo', displayName: 'Usuario de desarrollo' },
  company: { id: 'demo', code: 'DEMO', name: 'Empresa de desarrollo' },
  permissions: [],
};

interface SessionState {
  session: SessionResponse;
  loading: boolean;
  /** False when the backend returned a session (real permissions must be used). */
  isFallback: boolean;
}

/** Loads the token session once. Until the backend exists it falls back to a demo identity. */
export function useSession(): SessionState {
  const [state, setState] = useState<SessionState>({
    session: DEMO_SESSION,
    loading: true,
    isFallback: true,
  });

  useEffect(() => {
    let active = true;
    fetchSession()
      .then((session) => {
        if (active) {
          setState({ session, loading: false, isFallback: false });
        }
      })
      .catch(() => {
        if (active) {
          setState({ session: DEMO_SESSION, loading: false, isFallback: true });
        }
      });
    return () => {
      active = false;
    };
  }, []);

  return state;
}
