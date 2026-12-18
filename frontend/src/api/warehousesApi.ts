
import { createResourceClient } from './apiClient';
import type { Warehouse } from '../features/warehouses/types';

// Warehouses reuse the shared CRUD client, only the base path changes.
export const warehousesApi =
    createResourceClient<Warehouse>(
        '/api/v1/warehouses'
    );
