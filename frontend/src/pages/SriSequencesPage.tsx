import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { sriSequencesApi } from '../api/sriSequencesApi';
import { emissionPointsApi } from '../api/emissionPointsApi';
import { ApiError } from '../api/apiClient';
import type { PageResponse, SortDirection } from '../api/types';
import type { EmissionPoint } from '../features/emissionPoints/types';
import type {
    SriDocumentSequence,
    SriDocumentSequenceInput,
    SriDocumentSequencePayload,
    SriDocumentTypeOption,
} from '../features/sriSequences/types';

interface Props {
    permissions: string[];
}

type FieldErrors = Partial<Record<keyof SriDocumentSequenceInput, string>>;

const EMPTY_FORM: SriDocumentSequenceInput = {
    emissionPointId: '',
    sriDocumentTypeId: '',
    currentSequence: '0',
};

const PAGE_SIZE = 10;
const MAX_SEQUENCE = 999_999_999;

function formatSriNumber(value: number | string): string {
    const num = typeof value === 'number' ? value : Number(value);
    if (!Number.isFinite(num) || num < 0) return '000000000';
    return String(Math.floor(num)).padStart(9, '0');
}

function formatDateTime(value: string | null): string {
    if (!value) return '—';
    const parsed = new Date(value);
    if (Number.isNaN(parsed.getTime())) return value;
    return new Intl.DateTimeFormat('es-EC', {
        dateStyle: 'short',
        timeStyle: 'short',
    }).format(parsed);
}

function validate(data: SriDocumentSequenceInput): FieldErrors {
    const errors: FieldErrors = {};

    if (!data.emissionPointId) {
        errors.emissionPointId = 'Seleccioná un punto de emisión.';
    }

    if (!data.sriDocumentTypeId) {
        errors.sriDocumentTypeId = 'Seleccioná un tipo de comprobante SRI.';
    }

    const parsedSeq = Number(data.currentSequence.trim());
    if (
        data.currentSequence.trim() === '' ||
        !Number.isInteger(parsedSeq) ||
        parsedSeq < 0 ||
        parsedSeq > MAX_SEQUENCE
    ) {
        errors.currentSequence = 'Ingresá un entero entre 0 y 999999999.';
    }

    return errors;
}

function errorMessage(error: unknown): string {
    if (error instanceof ApiError) {
        if (error.status === 401) return 'La sesión no es válida.';
        if (error.status === 403) return 'No tenés permisos para esta operación.';
        if (error.status === 404) return 'El secuencial SRI no está disponible.';
        if (error.status === 409) {
            return 'Ya existe un secuencial activo para este punto de emisión y tipo de comprobante SRI.';
        }
        return error.message;
    }

    return 'No se pudo completar la operación.';
}

export function SriSequencesPage({ permissions }: Props) {
    const prefix = 'configuration.sequences';

    const canCreate = permissions.includes(`${prefix}.create`);
    const canUpdate = permissions.includes(`${prefix}.update`);
    const canAdjust = permissions.includes(`${prefix}.adjust`);

    const canReadEmissionPoints = permissions.includes(
        'configuration.emission_points.read'
    );

    const [data, setData] =
        useState<PageResponse<SriDocumentSequence> | null>(null);

    const [emissionPoints, setEmissionPoints] = useState<EmissionPoint[]>([]);
    const [documentTypes, setDocumentTypes] = useState<SriDocumentTypeOption[]>([]);

    const [referencesLoading, setReferencesLoading] = useState(true);
    const [referencesError, setReferencesError] = useState('');
    const [documentTypesError, setDocumentTypesError] = useState('');

    const [page, setPage] = useState(0);
    const [searchInput, setSearchInput] = useState('');
    const [search, setSearch] = useState('');
    const [sort, setSort] = useState('id');
    const [direction, setDirection] = useState<SortDirection>('ASC');
    const [revision, setRevision] = useState(0);

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [formOpen, setFormOpen] = useState(false);
    const [editingId, setEditingId] = useState<number | null>(null);
    const [form, setForm] = useState<SriDocumentSequenceInput>(EMPTY_FORM);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [formError, setFormError] = useState('');

    const [adjustTarget, setAdjustTarget] =
        useState<SriDocumentSequence | null>(null);
    const [adjustValue, setAdjustValue] = useState('');
    const [adjustError, setAdjustError] = useState('');

    const [detailItem, setDetailItem] =
        useState<SriDocumentSequence | null>(null);

    /** Loads read-only SRI document types catalog. */
    useEffect(() => {
        let active = true;
        setDocumentTypesError('');

        sriSequencesApi
            .listDocumentTypes()
            .then((items) => {
                if (active) setDocumentTypes(items);
            })
            .catch((err: unknown) => {
                if (active) {
                    setDocumentTypes([]);
                    setDocumentTypesError(errorMessage(err));
                }
            });

        return () => {
            active = false;
        };
    }, []);

    /** Loads emission points for reference selection and labels. */
    useEffect(() => {
        let active = true;

        if (!canReadEmissionPoints) {
            setEmissionPoints([]);
            setReferencesLoading(false);
            setReferencesError(
                'No tenés permiso para consultar puntos de emisión.'
            );
            return;
        }

        setReferencesLoading(true);
        setReferencesError('');

        async function loadEmissionPoints() {
            try {
                const first = await emissionPointsApi.list({
                    page: 0,
                    size: 100,
                    status: 'ALL',
                });

                const items = [...first.content];

                for (let current = 1; current < first.totalPages; current++) {
                    if (!active) return;

                    const next = await emissionPointsApi.list({
                        page: current,
                        size: 100,
                        status: 'ALL',
                    });

                    items.push(...next.content);
                }

                if (active) setEmissionPoints(items);
            } catch (err: unknown) {
                if (active) {
                    setEmissionPoints([]);
                    setReferencesError(errorMessage(err));
                }
            } finally {
                if (active) setReferencesLoading(false);
            }
        }

        void loadEmissionPoints();

        return () => {
            active = false;
        };
    }, [canReadEmissionPoints]);

    /** Loads the current page using server-side search, sorting and pagination. */
    useEffect(() => {
        let active = true;

        setLoading(true);
        setError('');

        sriSequencesApi
            .list({
                page,
                size: PAGE_SIZE,
                search,
                sort,
                direction,
            })
            .then((response) => {
                if (!active) return;

                if (page > 0 && page >= response.totalPages) {
                    setPage(Math.max(0, response.totalPages - 1));
                    return;
                }

                setData(response);
            })
            .catch((err: unknown) => {
                if (active) {
                    setData(null);
                    setError(errorMessage(err));
                }
            })
            .finally(() => {
                if (active) setLoading(false);
            });

        return () => {
            active = false;
        };
    }, [page, search, sort, direction, revision]);

    const activeEmissionPoints = emissionPoints.filter((item) => item.isActive);

    const canSelectEmissionPoint =
        canReadEmissionPoints && !referencesLoading && !referencesError;

    function emissionPointLabel(id: string): string {
        const item = emissionPoints.find((point) => point.id === id);
        return item ? `${item.code} - ${item.name}` : id;
    }

    function documentTypeLabel(id: number): string {
        const item = documentTypes.find((type) => type.id === id);
        return item ? `${item.code} - ${item.name}` : `#${id}`;
    }

    function refresh() {
        setRevision((previous) => previous + 1);
    }

    function closePanels() {
        setFormOpen(false);
        setEditingId(null);
        setFieldErrors({});
        setFormError('');
        setAdjustTarget(null);
        setAdjustValue('');
        setAdjustError('');
        setDetailItem(null);
    }

    function openCreate() {
        if (!canCreate || !canSelectEmissionPoint) return;

        closePanels();
        setForm({ ...EMPTY_FORM });
        setFormOpen(true);
    }

    function openEdit(item: SriDocumentSequence) {
        if (!canUpdate) return;

        closePanels();
        setEditingId(item.id);
        setForm({
            emissionPointId: item.emissionPointId,
            sriDocumentTypeId: String(item.sriDocumentTypeId),
            currentSequence: String(item.currentSequence),
        });
        setFormOpen(true);
    }

    function openAdjust(item: SriDocumentSequence) {
        if (!canAdjust) return;

        closePanels();
        setAdjustTarget(item);
        setAdjustValue(String(item.currentSequence));
        setAdjustError('');
    }

    function openDetail(item: SriDocumentSequence) {
        closePanels();
        setDetailItem(item);
    }

    function changeField<K extends keyof SriDocumentSequenceInput>(
        field: K,
        value: SriDocumentSequenceInput[K]
    ) {
        setForm((previous) => ({
            ...previous,
            [field]: value,
        }));

        setFieldErrors((previous) => ({
            ...previous,
            [field]: undefined,
        }));
    }

    async function handleSave(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (busy || (editingId ? !canUpdate : !canCreate)) {
            return;
        }

        if (!editingId && !canSelectEmissionPoint) return;

        const errors = validate(form);

        if (
            !editingId &&
            canSelectEmissionPoint &&
            !activeEmissionPoints.some((item) => item.id === form.emissionPointId)
        ) {
            errors.emissionPointId = 'El punto de emisión debe estar activo.';
        }

        setFieldErrors(errors);
        setFormError('');

        if (Object.keys(errors).length > 0) return;

        setBusy(true);
        setSuccess('');

        const payload: SriDocumentSequencePayload = {
            emissionPointId: form.emissionPointId,
            sriDocumentTypeId: Number(form.sriDocumentTypeId),
            currentSequence: Number(form.currentSequence.trim()),
        };

        try {
            if (editingId != null) {
                await sriSequencesApi.update(editingId, payload);
                setSuccess('Secuencial SRI actualizado correctamente.');
            } else {
                await sriSequencesApi.create(payload);
                setSuccess('Secuencial SRI creado correctamente.');
                setPage(0);
            }

            closePanels();
            refresh();
        } catch (err: unknown) {
            setFormError(errorMessage(err));

            if (err instanceof ApiError && err.errors) {
                const nextErrors: FieldErrors = {};

                for (const field of [
                    'emissionPointId',
                    'sriDocumentTypeId',
                    'currentSequence',
                ] as const) {
                    const message = err.errors[field]?.[0];
                    if (message) nextErrors[field] = message;
                }

                setFieldErrors(nextErrors);
            }
        } finally {
            setBusy(false);
        }
    }

    async function handleAdjustSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (!adjustTarget || !canAdjust || busy) return;

        const parsed = Number(adjustValue.trim());
        if (
            adjustValue.trim() === '' ||
            !Number.isInteger(parsed) ||
            parsed < 0 ||
            parsed > MAX_SEQUENCE
        ) {
            setAdjustError('Ingresá un entero entre 0 y 999999999.');
            return;
        }

        if (
            !window.confirm(
                `¿Deseás ajustar el secuencial a ${formatSriNumber(parsed)}?`
            )
        ) {
            return;
        }

        setBusy(true);
        setAdjustError('');
        setError('');
        setSuccess('');

        try {
            await sriSequencesApi.adjust(adjustTarget.id, parsed);
            setSuccess('Secuencial SRI ajustado correctamente.');
            closePanels();
            refresh();
        } catch (err: unknown) {
            setAdjustError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    const totalPages = data?.totalPages ?? 0;
    const panelOpen = formOpen || adjustTarget !== null;

    return (
        <section className="master-page">
            <header className="master-header">
                <div>
                    <h1>Secuencias SRI</h1>
                    <p>
                        Administración de secuenciales de comprobantes electrónicos
                        por punto de emisión.
                    </p>
                </div>

                <button
                    type="button"
                    className="master-primary"
                    disabled={
                        !canCreate ||
                        busy ||
                        panelOpen ||
                        !canSelectEmissionPoint ||
                        activeEmissionPoints.length === 0 ||
                        documentTypes.length === 0
                    }
                    onClick={openCreate}
                >
                    + Nuevo secuencial SRI
                </button>
            </header>

            {success && (
                <div className="master-success" role="status">
                    {success}
                </div>
            )}

            {error && (
                <div className="master-error" role="alert">
                    {error}
                </div>
            )}

            {referencesError && (
                <div className="master-error" role="alert">
                    {referencesError} No se pueden seleccionar nuevos puntos de
                    emisión.
                </div>
            )}

            {documentTypesError && (
                <div className="master-error" role="alert">
                    No se pudo cargar el catálogo de tipos de comprobante SRI:{' '}
                    {documentTypesError}
                </div>
            )}

            {canSelectEmissionPoint && activeEmissionPoints.length === 0 && (
                <p>
                    No hay puntos de emisión activos disponibles para crear
                    secuenciales SRI.
                </p>
            )}

            {formOpen && (
                <form
                    className="master-form"
                    onSubmit={handleSave}
                    noValidate
                >
                    <h2>
                        {editingId != null
                            ? 'Editar secuencial SRI'
                            : 'Nuevo secuencial SRI'}
                    </h2>

                    {formError && (
                        <div className="master-error" role="alert">
                            {formError}
                        </div>
                    )}

                    <div className="master-form-grid">
                        <label>
                            Punto de emisión *
                            <select
                                value={form.emissionPointId}
                                disabled={!canSelectEmissionPoint || busy}
                                aria-invalid={!!fieldErrors.emissionPointId}
                                onChange={(e) =>
                                    changeField('emissionPointId', e.target.value)
                                }
                            >
                                <option value="">Seleccionar punto de emisión</option>

                                {form.emissionPointId &&
                                    !activeEmissionPoints.some(
                                        (item) => item.id === form.emissionPointId
                                    ) && (
                                        <option value={form.emissionPointId} disabled>
                                            {emissionPointLabel(form.emissionPointId)}
                                            {' (no disponible para selección)'}
                                        </option>
                                    )}

                                {activeEmissionPoints.map((item) => (
                                    <option key={item.id} value={item.id}>
                                        {item.code} - {item.name}
                                    </option>
                                ))}
                            </select>
                            <small className="master-field-error">
                                {fieldErrors.emissionPointId}
                            </small>
                        </label>

                        <label>
                            Tipo de comprobante SRI *
                            <select
                                value={form.sriDocumentTypeId}
                                disabled={documentTypes.length === 0 || busy}
                                aria-invalid={!!fieldErrors.sriDocumentTypeId}
                                onChange={(e) =>
                                    changeField('sriDocumentTypeId', e.target.value)
                                }
                            >
                                <option value="">Seleccionar tipo de comprobante</option>

                                {documentTypes.map((item) => (
                                    <option key={item.id} value={String(item.id)}>
                                        {item.code} - {item.name}
                                    </option>
                                ))}
                            </select>
                            <small className="master-field-error">
                                {fieldErrors.sriDocumentTypeId}
                            </small>
                        </label>

                        <label>
                            Secuencial actual *
                            <input
                                type="number"
                                min={0}
                                max={MAX_SEQUENCE}
                                step={1}
                                value={form.currentSequence}
                                disabled={editingId != null || busy}
                                aria-invalid={!!fieldErrors.currentSequence}
                                onChange={(e) =>
                                    changeField('currentSequence', e.target.value)
                                }
                            />
                            {editingId != null ? (
                                <small className="master-hint">
                                    Para modificar el contador usá la acción Ajustar.
                                </small>
                            ) : (
                                <small className="master-field-error">
                                    {fieldErrors.currentSequence}
                                </small>
                            )}
                        </label>
                    </div>

                    <div className="master-preview">
                        <span>Formato SRI (9 dígitos):</span>
                        <code>{formatSriNumber(form.currentSequence)}</code>
                    </div>

                    <div className="master-actions" style={{ marginTop: 16 }}>
                        <button
                            type="submit"
                            className="master-primary"
                            disabled={
                                busy || (editingId != null ? !canUpdate : !canCreate)
                            }
                        >
                            {busy ? 'Guardando...' : 'Guardar'}
                        </button>

                        <button
                            type="button"
                            disabled={busy}
                            onClick={closePanels}
                        >
                            Cancelar
                        </button>
                    </div>
                </form>
            )}

            {adjustTarget && (
                <form
                    className="master-form"
                    onSubmit={handleAdjustSubmit}
                    noValidate
                >
                    <h2>Ajustar secuencial SRI #{adjustTarget.id}</h2>

                    {adjustError && (
                        <div className="master-error" role="alert">
                            {adjustError}
                        </div>
                    )}

                    <div className="master-form-grid">
                        <label>
                            Punto de emisión
                            <input
                                value={emissionPointLabel(adjustTarget.emissionPointId)}
                                disabled
                            />
                        </label>

                        <label>
                            Tipo de comprobante SRI
                            <input
                                value={documentTypeLabel(adjustTarget.sriDocumentTypeId)}
                                disabled
                            />
                        </label>

                        <label>
                            Secuencial actual
                            <input
                                value={formatSriNumber(adjustTarget.currentSequence)}
                                disabled
                            />
                        </label>

                        <label>
                            Nuevo secuencial *
                            <input
                                type="number"
                                min={0}
                                max={MAX_SEQUENCE}
                                step={1}
                                value={adjustValue}
                                disabled={busy}
                                aria-invalid={!!adjustError}
                                onChange={(e) => {
                                    setAdjustValue(e.target.value);
                                    setAdjustError('');
                                }}
                            />
                            <small className="master-hint">
                                Rango permitido: 0 a 999999999.
                            </small>
                        </label>
                    </div>

                    <div className="master-preview">
                        <span>Nuevo formato SRI:</span>
                        <code>{formatSriNumber(adjustValue)}</code>
                    </div>

                    <div className="master-actions" style={{ marginTop: 16 }}>
                        <button
                            type="submit"
                            className="master-primary"
                            disabled={busy || !canAdjust}
                        >
                            {busy ? 'Ajustando...' : 'Confirmar ajuste'}
                        </button>

                        <button
                            type="button"
                            disabled={busy}
                            onClick={closePanels}
                        >
                            Cancelar
                        </button>
                    </div>
                </form>
            )}

            {detailItem && (
                <div className="master-detail">
                    <div className="master-detail-header">
                        <h2>Detalle de secuencial SRI #{detailItem.id}</h2>
                        <button type="button" onClick={() => setDetailItem(null)}>
                            Cerrar
                        </button>
                    </div>

                    <div className="master-detail-grid">
                        <div className="master-detail-item">
                            <span>Punto de emisión</span>
                            <strong>
                                {emissionPointLabel(detailItem.emissionPointId)}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Tipo de comprobante SRI</span>
                            <strong>
                                {documentTypeLabel(detailItem.sriDocumentTypeId)}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Secuencial actual</span>
                            <strong className="master-mono">
                                {formatSriNumber(detailItem.currentSequence)} (
                                {detailItem.currentSequence})
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>ID Punto de emisión</span>
                            <strong className="master-mono">
                                {detailItem.emissionPointId}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Creado por / Fecha</span>
                            <strong>
                                {detailItem.createdBy || '—'} ·{' '}
                                {formatDateTime(detailItem.createdAt)}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Actualizado por / Fecha</span>
                            <strong>
                                {detailItem.updatedBy || '—'} ·{' '}
                                {formatDateTime(detailItem.updatedAt)}
                            </strong>
                        </div>
                    </div>
                </div>
            )}

            <form
                className="master-toolbar"
                onSubmit={(event) => {
                    event.preventDefault();
                    setPage(0);
                    setSearch(searchInput.trim());
                }}
            >
                <input
                    aria-label="Buscar secuenciales SRI"
                    placeholder="Buscar por secuencial o ID de comprobante..."
                    value={searchInput}
                    onChange={(e) => setSearchInput(e.target.value)}
                />

                <button type="submit">Buscar</button>

                <select
                    aria-label="Ordenar por"
                    value={sort}
                    onChange={(e) => {
                        setPage(0);
                        setSort(e.target.value);
                    }}
                >
                    <option value="id">ID</option>
                    <option value="current_sequence">Secuencial actual</option>
                    <option value="sri_document_type_id">Tipo de comprobante</option>
                    <option value="emission_point_id">Punto de emisión</option>
                    <option value="created_at">Fecha de creación</option>
                </select>

                <select
                    aria-label="Dirección del orden"
                    value={direction}
                    onChange={(e) => {
                        setPage(0);
                        setDirection(e.target.value as SortDirection);
                    }}
                >
                    <option value="ASC">Ascendente</option>
                    <option value="DESC">Descendente</option>
                </select>
            </form>

            <div className="master-table-wrapper">
                <table className="master-table">
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Punto de emisión</th>
                            <th>Tipo de comprobante SRI</th>
                            <th>Secuencial actual</th>
                            <th>Actualizado</th>
                            <th>Acciones</th>
                        </tr>
                    </thead>

                    <tbody>
                        {loading ? (
                            <tr>
                                <td colSpan={6}>Cargando secuencias SRI...</td>
                            </tr>
                        ) : !data ? (
                            <tr>
                                <td colSpan={6}>No se pudo cargar el listado.</td>
                            </tr>
                        ) : data.content.length === 0 ? (
                            <tr>
                                <td colSpan={6}>
                                    No se encontraron secuencias SRI.
                                </td>
                            </tr>
                        ) : (
                            data.content.map((item) => (
                                <tr key={item.id}>
                                    <td className="master-mono">{item.id}</td>
                                    <td>{emissionPointLabel(item.emissionPointId)}</td>
                                    <td>{documentTypeLabel(item.sriDocumentTypeId)}</td>
                                    <td className="master-mono">
                                        {formatSriNumber(item.currentSequence)}
                                    </td>
                                    <td>
                                        {formatDateTime(
                                            item.updatedAt || item.createdAt
                                        )}
                                    </td>

                                    <td>
                                        <div className="master-actions">
                                            <button
                                                type="button"
                                                disabled={busy}
                                                onClick={() => openDetail(item)}
                                            >
                                                Ver
                                            </button>

                                            <button
                                                type="button"
                                                disabled={!canUpdate || busy || panelOpen}
                                                onClick={() => openEdit(item)}
                                            >
                                                Editar
                                            </button>

                                            <button
                                                type="button"
                                                disabled={!canAdjust || busy || panelOpen}
                                                onClick={() => openAdjust(item)}
                                            >
                                                Ajustar
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            ))
                        )}
                    </tbody>
                </table>
            </div>

            <footer className="master-pagination">
                <span>Total: {data?.totalElements ?? 0} registros</span>

                <div className="master-actions">
                    <button
                        type="button"
                        disabled={page === 0 || loading}
                        onClick={() => setPage((previous) => previous - 1)}
                    >
                        Anterior
                    </button>

                    <span>
                        Página {totalPages === 0 ? 0 : page + 1} de {totalPages}
                    </span>

                    <button
                        type="button"
                        disabled={page + 1 >= totalPages || loading}
                        onClick={() => setPage((previous) => previous + 1)}
                    >
                        Siguiente
                    </button>
                </div>
            </footer>
        </section>
    );
}
