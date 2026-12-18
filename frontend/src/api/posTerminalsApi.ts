
import { createResourceClient } from './apiClient';
import type { PosTerminal } from '../features/posTerminals/types';

// POS terminals reuse the shared CRUD client, only the base path changes.
export const posTerminalsApi =
    createResourceClient<PosTerminal>(
        '/api/v1/pos-terminals'
    );
