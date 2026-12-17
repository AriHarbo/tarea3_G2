
export interface EmissionPoint {
    id: string;
    establishmentId: string;
    code: string;
    name: string;
    isActive: boolean;
}

export interface EmissionPointInput {
    establishmentId: string;
    code: string;
    name: string;
}
