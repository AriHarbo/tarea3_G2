export interface SriDocumentSequence {
    id: number;
    companyId: string;
    emissionPointId: string;
    sriDocumentTypeId: number;
    currentSequence: number;
    createdAt: string | null;
    createdBy: string | null;
    updatedAt: string | null;
    updatedBy: string | null;
}

export interface SriDocumentTypeOption {
    id: number;
    code: string;
    name: string;
}

export interface SriDocumentSequenceInput {
    emissionPointId: string;
    sriDocumentTypeId: string;
    currentSequence: string;
}

export interface SriDocumentSequencePayload {
    emissionPointId: string;
    sriDocumentTypeId: number;
    currentSequence: number;
}
