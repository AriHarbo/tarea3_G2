export type ResetPolicy = 'NEVER' | 'YEARLY' | 'MONTHLY';

export interface DocumentSequence {
    id: number;
    companyId: string;
    documentType: string;
    establishmentId: string | null;
    periodKey: string;
    prefix: string;
    padding: number;
    resetPolicy: ResetPolicy;
    nextValue: number;
    isActive: boolean;
    createdAt: string | null;
    createdBy: string | null;
    updatedAt: string | null;
    updatedBy: string | null;
}

export interface DocumentSequenceInput {
    documentType: string;
    establishmentId: string;
    periodKey: string;
    prefix: string;
    padding: string;
    resetPolicy: ResetPolicy;
    nextValue: string;
    isActive: boolean;
}

export interface DocumentSequencePayload {
    documentType: string;
    establishmentId: string | null;
    periodKey: string;
    prefix: string;
    padding: number;
    resetPolicy: ResetPolicy;
    nextValue: number;
    isActive: boolean;
}
