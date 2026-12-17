
export interface Establishment {
    id: string;
    code: string;
    name: string;
    address: string;
    phone: string | null;
    isMain: boolean;
    isActive: boolean;
}

export interface EstablishmentInput {
    code: string;
    name: string;
    address: string;
    phone: string;
    isMain: boolean;
}
