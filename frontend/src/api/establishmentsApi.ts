
import { createResourceClient } from './apiClient';
import type { Establishment } from '../features/establishments/types';

export const establishmentsApi =
    createResourceClient<Establishment>(
        '/api/v1/establishments'
    );
