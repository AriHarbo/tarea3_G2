import { createResourceClient, request } from './apiClient';
import type {
    DocumentSequence,
    DocumentSequencePayload,
} from '../features/documentSequences/types';

const BASE_PATH = '/api/v1/document-sequences';

const baseClient = createResourceClient<DocumentSequence>(BASE_PATH);

export const documentSequencesApi = {
    list: baseClient.list,
    get: baseClient.get,
    create(body: DocumentSequencePayload): Promise<DocumentSequence> {
        return baseClient.create(body);
    },
    update(id: number, body: DocumentSequencePayload): Promise<DocumentSequence> {
        return baseClient.update(id, body);
    },
    adjust(id: number, nextValue: number): Promise<DocumentSequence> {
        return request<DocumentSequence>(`${BASE_PATH}/${id}/adjust`, {
            method: 'PATCH',
            body: { nextValue },
        });
    },
    changeStatus(id: number, isActive: boolean): Promise<DocumentSequence> {
        return baseClient.changeStatus(id, isActive);
    },
};
