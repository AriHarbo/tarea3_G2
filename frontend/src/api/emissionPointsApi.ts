
import { createResourceClient } from './apiClient';
import type { EmissionPoint } from '../features/emissionPoints/types';

export const emissionPointsApi =
    createResourceClient<EmissionPoint>(
        '/api/v1/emission-points'
    );
