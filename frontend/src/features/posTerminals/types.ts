
// Allowed states of a POS terminal, stored as text on the backend.
export type PosTerminalStatus = 'ACTIVE' | 'INACTIVE' | 'MAINTENANCE';

// POS terminal as returned by the API.
export interface PosTerminal {
    id: string;
    emissionPointId: string;
    code: string;
    name: string;
    status: PosTerminalStatus;
}

// Fields the form sends when creating or editing a POS terminal.
export interface PosTerminalInput {
    emissionPointId: string;
    code: string;
    name: string;
    status: PosTerminalStatus;
}
