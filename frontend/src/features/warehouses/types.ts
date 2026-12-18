
// Warehouse as returned by the API.
export interface Warehouse {
    id: string;
    establishmentId: string;
    code: string;
    name: string;
    address: string | null;
    defaultCostCenterId: number | null;
    profitCenterId: number | null;
    isMain: boolean;
    isActive: boolean;
}

// Fields the form sends when creating or editing a warehouse.
export interface WarehouseInput {
    establishmentId: string;
    code: string;
    name: string;
    address: string;
    defaultCostCenterId: string;
    profitCenterId: string;
    isMain: boolean;
}
