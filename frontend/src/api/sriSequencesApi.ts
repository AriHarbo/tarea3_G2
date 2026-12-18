import { createResourceClient, request } from './apiClient';
import type {
    SriDocumentSequence,
    SriDocumentSequencePayload,
    SriDocumentTypeOption,
} from '../features/sriSequences/types';

const BASE_PATH = '/api/v1/sri-document-sequences';

const baseClient = createResourceClient<SriDocumentSequence>(BASE_PATH);

export const sriSequencesApi = {
    list: baseClient.list,
    get: baseClient.get,
    create(body: SriDocumentSequencePayload): Promise<SriDocumentSequence> {
        return baseClient.create(body);
    },
    update(id: number, body: SriDocumentSequencePayload): Promise<SriDocumentSequence> {
        return baseClient.update(id, body);
    },
    adjust(id: number, currentSequence: number): Promise<SriDocumentSequence> {
        return request<SriDocumentSequence>(`${BASE_PATH}/${id}/adjust`, {
            method: 'PATCH',
            body: { currentSequence },
        });
    },
    listDocumentTypes(): Promise<SriDocumentTypeOption[]> {
        return request<SriDocumentTypeOption[]>(`${BASE_PATH}/document-types`);
    },
};
