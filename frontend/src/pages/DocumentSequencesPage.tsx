import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { documentSequencesApi } from '../api/documentSequencesApi';
import { establishmentsApi } from '../api/establishmentsApi';
import { ApiError } from '../api/apiClient';
import type {
    PageResponse,
    RecordStatus,
    SortDirection,
} from '../api/types';
import type { Establishment } from '../features/establishments/types';
import type {
    DocumentSequence,
    DocumentSequenceInput,
    DocumentSequencePayload,
    ResetPolicy,
} from '../features/documentSequences/types';

interface Props {
    permissions: string[];
}

type FieldErrors = Partial<Record<keyof DocumentSequenceInput, string>>;

const EMPTY_FORM: DocumentSequenceInput = {
    documentType: '',
    establishmentId: '',
    periodKey: '',
    prefix: '',
    padding: '6',
    resetPolicy: 'NEVER',
    nextValue: '1',
    isActive: true,
};

const PAGE_SIZE = 10;

const RESET_POLICY_LABELS: Record<ResetPolicy, string> = {
    NEVER: 'Sin reinicio',
    YEARLY: 'Anual',
    MONTHLY: 'Mensual',
};

function formatPreview(prefix: string, nextValue: number | string, padding: number | string): string {
    const num = typeof nextValue === 'number' ? nextValue : Number(nextValue);
    const pad = typeof padding === 'number' ? padding : Number(padding);
    const safeVal = Number.isFinite(num) && num >= 0 ? Math.floor(num) : 0;
    const safePad = Number.isFinite(pad) && pad >= 1 ? Math.min(Math.floor(pad), 18) : 1;
    return `${prefix.trim()}${String(safeVal).padStart(safePad, '0')}`;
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

function validate(data: DocumentSequenceInput): FieldErrors {
    const errors: FieldErrors = {};

    const docType = data.documentType.trim();
    if (!docType || docType.length > 40) {
        errors.documentType = 'Ingresá un tipo de documento de hasta 40 caracteres.';
    }

    const prefix = data.prefix.trim();
    if (!prefix || prefix.length > 10) {
        errors.prefix = 'Ingresá un prefijo de hasta 10 caracteres.';
    }

    const padding = Number(data.padding.trim());
    if (
        data.padding.trim() === '' ||
        !Number.isInteger(padding) ||
        padding < 1 ||
        padding > 18
    ) {
        errors.padding = 'El relleno debe ser un entero entre 1 y 18.';
    }

    const nextValue = Number(data.nextValue.trim());
    if (
        data.nextValue.trim() === '' ||
        !Number.isInteger(nextValue) ||
        nextValue < 1
    ) {
        errors.nextValue = 'El siguiente número debe ser un entero mayor o igual a 1.';
    }

    const period = data.periodKey.trim();
    if (data.resetPolicy === 'YEARLY' && !/^\d{4}$/.test(period)) {
        errors.periodKey = 'Para política anual usá el formato YYYY (ej. 2026).';
    } else if (
        data.resetPolicy === 'MONTHLY' &&
        !/^\d{4}-(0[1-9]|1[0-2])$/.test(period)
    ) {
        errors.periodKey = 'Para política mensual usá el formato YYYY-MM (ej. 2026-12).';
    }

    return errors;
}

function errorMessage(error: unknown): string {
    if (error instanceof ApiError) {
        if (error.status === 401) return 'La sesión no es válida.';
        if (error.status === 403) return 'No tenés permisos para esta operación.';
        if (error.status === 404) return 'La secuencia de documento no está disponible.';
        if (error.status === 409) {
            return 'Ya existe una secuencia activa para ese tipo de documento, establecimiento y período.';
        }
        return error.message;
    }

    return 'No se pudo completar la operación.';
}

export function DocumentSequencesPage({ permissions }: Props) {
    const prefix = 'configuration.sequences';

    const canCreate = permissions.includes(`${prefix}.create`);
    const canUpdate = permissions.includes(`${prefix}.update`);
    const canAdjust = permissions.includes(`${prefix}.adjust`);

    const canReadEstablishments = permissions.includes(
        'configuration.establishments.read'
    );

    const [data, setData] =
        useState<PageResponse<DocumentSequence> | null>(null);

    const [establishments, setEstablishments] = useState<Establishment[]>([]);
    const [referencesLoading, setReferencesLoading] = useState(true);
    const [referencesError, setReferencesError] = useState('');

    const [page, setPage] = useState(0);
    const [searchInput, setSearchInput] = useState('');
    const [search, setSearch] = useState('');
    const [status, setStatus] = useState<RecordStatus>('ALL');
    const [sort, setSort] = useState('id');
    const [direction, setDirection] = useState<SortDirection>('ASC');
    const [revision, setRevision] = useState(0);

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [formOpen, setFormOpen] = useState(false);
    const [editingId, setEditingId] = useState<number | null>(null);
    const [form, setForm] = useState<DocumentSequenceInput>(EMPTY_FORM);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [formError, setFormError] = useState('');

    const [adjustTarget, setAdjustTarget] =
        useState<DocumentSequence | null>(null);
    const [adjustValue, setAdjustValue] = useState('');
    const [adjustError, setAdjustError] = useState('');

    const [detailItem, setDetailItem] =
        useState<DocumentSequence | null>(null);

    /** Loads establishments for optional reference selection and labels. */
    useEffect(() => {
        let active = true;

        if (!canReadEstablishments) {
            setEstablishments([]);
            setReferencesLoading(false);
            setReferencesError(
                'No tenés permiso para consultar establecimientos.'
            );
            return;
        }

        setReferencesLoading(true);
        setReferencesError('');

        async function loadEstablishments() {
            try {
                const first = await establishmentsApi.list({
                    page: 0,
                    size: 100,
                    status: 'ALL',
                });

                const items = [...first.content];

                for (let current = 1; current < first.totalPages; current++) {
                    if (!active) return;

                    const next = await establishmentsApi.list({
                        page: current,
                        size: 100,
                        status: 'ALL',
                    });

                    items.push(...next.content);
                }

                if (active) setEstablishments(items);
            } catch (err: unknown) {
                if (active) {
                    setEstablishments([]);
                    setReferencesError(errorMessage(err));
                }
            } finally {
                if (active) setReferencesLoading(false);
            }
        }

        void loadEstablishments();

        return () => {
            active = false;
        };
    }, [canReadEstablishments]);

    /** Loads the current page using server-side filters and sorting. */
    useEffect(() => {
        let active = true;

        setLoading(true);
        setError('');

        documentSequencesApi
            .list({
                page,
                size: PAGE_SIZE,
                search,
                status,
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
    }, [page, search, status, sort, direction, revision]);

    const activeEstablishments = establishments.filter((item) => item.isActive);

    const canSelectEstablishment =
        canReadEstablishments && !referencesLoading && !referencesError;

    function establishmentLabel(id: string | null): string {
        if (!id) return 'Toda la empresa';
        const item = establishments.find((est) => est.id === id);
        return item ? `${item.code} - ${item.name}` : id;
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
        if (!canCreate) return;

        closePanels();
        setForm({ ...EMPTY_FORM });
        setFormOpen(true);
    }

    function openEdit(item: DocumentSequence) {
        if (!canUpdate) return;

        closePanels();
        setEditingId(item.id);
        setForm({
            documentType: item.documentType,
            establishmentId: item.establishmentId ?? '',
            periodKey: item.periodKey ?? '',
            prefix: item.prefix,
            padding: String(item.padding),
            resetPolicy: item.resetPolicy,
            nextValue: String(item.nextValue),
            isActive: item.isActive,
        });
        setFormOpen(true);
    }

    function openAdjust(item: DocumentSequence) {
        if (!canAdjust) return;

        closePanels();
        setAdjustTarget(item);
        setAdjustValue(String(item.nextValue));
        setAdjustError('');
    }

    function openDetail(item: DocumentSequence) {
        closePanels();
        setDetailItem(item);
    }

    function changeField<K extends keyof DocumentSequenceInput>(
        field: K,
        value: DocumentSequenceInput[K]
    ) {
        setForm((previous) => {
            const next = { ...previous, [field]: value };
            if (field === 'resetPolicy' && value === 'NEVER') {
                next.periodKey = '';
            }
            return next;
        });

        setFieldErrors((previous) => ({
            ...previous,
            [field]: undefined,
            ...(field === 'resetPolicy' ? { periodKey: undefined } : {}),
        }));
    }

    async function handleSave(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (busy || (editingId != null ? !canUpdate : !canCreate)) {
            return;
        }

        const errors = validate(form);

        if (
            form.establishmentId &&
            canSelectEstablishment &&
            !activeEstablishments.some((item) => item.id === form.establishmentId)
        ) {
            errors.establishmentId = 'El establecimiento seleccionado debe estar activo.';
        }

        setFieldErrors(errors);
        setFormError('');

        if (Object.keys(errors).length > 0) return;

        setBusy(true);
        setSuccess('');

        const payload: DocumentSequencePayload = {
            documentType: form.documentType.trim(),
            establishmentId: form.establishmentId ? form.establishmentId : null,
            periodKey:
                form.resetPolicy === 'NEVER' ? '' : form.periodKey.trim(),
            prefix: form.prefix.trim(),
            padding: Number(form.padding.trim()),
            resetPolicy: form.resetPolicy,
            nextValue: Number(form.nextValue.trim()),
            isActive: form.isActive,
        };

        try {
            if (editingId != null) {
                await documentSequencesApi.update(editingId, payload);
                setSuccess('Secuencia de documento actualizada correctamente.');
            } else {
                await documentSequencesApi.create(payload);
                setSuccess('Secuencia de documento creada correctamente.');
                setPage(0);
            }

            closePanels();
            refresh();
        } catch (err: unknown) {
            setFormError(errorMessage(err));

            if (err instanceof ApiError && err.errors) {
                const nextErrors: FieldErrors = {};

                for (const field of [
                    'documentType',
                    'establishmentId',
                    'periodKey',
                    'prefix',
                    'padding',
                    'resetPolicy',
                    'nextValue',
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
            parsed < 1
        ) {
            setAdjustError('El siguiente número debe ser un entero mayor o igual a 1.');
            return;
        }

        const preview = formatPreview(
            adjustTarget.prefix,
            parsed,
            adjustTarget.padding
        );

        if (
            !window.confirm(
                `¿Deseás ajustar el siguiente número de "${adjustTarget.documentType}" a ${parsed} (${preview})?`
            )
        ) {
            return;
        }

        setBusy(true);
        setAdjustError('');
        setError('');
        setSuccess('');

        try {
            await documentSequencesApi.adjust(adjustTarget.id, parsed);
            setSuccess('Siguiente número ajustado correctamente.');
            closePanels();
            refresh();
        } catch (err: unknown) {
            setAdjustError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    async function handleStatus(item: DocumentSequence) {
        if (!canUpdate || busy) return;

        const nextStatus = !item.isActive;
        const action = nextStatus ? 'activar' : 'inactivar';

        if (!window.confirm(`¿Deseás ${action} la secuencia ${item.documentType}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await documentSequencesApi.changeStatus(item.id, nextStatus);
            setSuccess('Estado actualizado correctamente.');
            refresh();
        } catch (err: unknown) {
            setError(errorMessage(err));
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
                    <h1>Secuencias de documentos</h1>
                    <p>
                        Administración de secuencias internas por tipo de documento,
                        establecimiento y período.
                    </p>
                </div>

                <button
                    type="button"
                    className="master-primary"
                    disabled={!canCreate || busy || panelOpen}
                    onClick={openCreate}
                >
                    + Nueva secuencia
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
                    {referencesError} Las secuencias se pueden crear a nivel de toda
                    la empresa.
                </div>
            )}

            {formOpen && (
                <form
                    className="master-form"
                    onSubmit={handleSave}
                    noValidate
                >
                    <h2>
                        {editingId != null
                            ? 'Editar secuencia de documento'
                            : 'Nueva secuencia de documento'}
                    </h2>

                    {formError && (
                        <div className="master-error" role="alert">
                            {formError}
                        </div>
                    )}

                    <div className="master-form-grid">
                        <label>
                            Tipo de documento *
                            <input
                                value={form.documentType}
                                maxLength={40}
                                placeholder="Ej. INVOICE, RECEIPT, ORDER"
                                disabled={busy}
                                aria-invalid={!!fieldErrors.documentType}
                                onChange={(e) =>
                                    changeField('documentType', e.target.value)
                                }
                            />
                            <small className="master-field-error">
                                {fieldErrors.documentType}
                            </small>
                        </label>

                        <label>
                            Establecimiento (opcional)
                            <select
                                value={form.establishmentId}
                                disabled={!canSelectEstablishment || busy}
                                aria-invalid={!!fieldErrors.establishmentId}
                                onChange={(e) =>
                                    changeField('establishmentId', e.target.value)
                                }
                            >
                                <option value="">Toda la empresa</option>

                                {form.establishmentId &&
                                    !activeEstablishments.some(
                                        (item) => item.id === form.establishmentId
                                    ) && (
                                        <option value={form.establishmentId} disabled>
                                            {establishmentLabel(form.establishmentId)}
                                            {' (no disponible para selección)'}
                                        </option>
                                    )}

                                {activeEstablishments.map((item) => (
                                    <option key={item.id} value={item.id}>
                                        {item.code} - {item.name}
                                    </option>
                                ))}
                            </select>
                            <small className="master-field-error">
                                {fieldErrors.establishmentId}
                            </small>
                        </label>

                        <label>
                            Prefijo *
                            <input
                                value={form.prefix}
                                maxLength={10}
                                placeholder="Ej. FAC-"
                                disabled={busy}
                                aria-invalid={!!fieldErrors.prefix}
                                onChange={(e) => changeField('prefix', e.target.value)}
                            />
                            <small className="master-field-error">
                                {fieldErrors.prefix}
                            </small>
                        </label>

                        <label>
                            Relleno de ceros (1–18) *
                            <input
                                type="number"
                                min={1}
                                max={18}
                                step={1}
                                value={form.padding}
                                disabled={busy}
                                aria-invalid={!!fieldErrors.padding}
                                onChange={(e) => changeField('padding', e.target.value)}
                            />
                            <small className="master-field-error">
                                {fieldErrors.padding}
                            </small>
                        </label>

                        <label>
                            Política de reinicio *
                            <select
                                value={form.resetPolicy}
                                disabled={busy}
                                aria-invalid={!!fieldErrors.resetPolicy}
                                onChange={(e) =>
                                    changeField(
                                        'resetPolicy',
                                        e.target.value as ResetPolicy
                                    )
                                }
                            >
                                <option value="NEVER">Sin reinicio (NEVER)</option>
                                <option value="YEARLY">Anual (YEARLY)</option>
                                <option value="MONTHLY">Mensual (MONTHLY)</option>
                            </select>
                            <small className="master-field-error">
                                {fieldErrors.resetPolicy}
                            </small>
                        </label>

                        <label>
                            Clave de período
                            <input
                                value={form.periodKey}
                                maxLength={7}
                                disabled={form.resetPolicy === 'NEVER' || busy}
                                placeholder={
                                    form.resetPolicy === 'YEARLY'
                                        ? 'YYYY (ej. 2026)'
                                        : form.resetPolicy === 'MONTHLY'
                                          ? 'YYYY-MM (ej. 2026-12)'
                                          : 'No aplica'
                                }
                                aria-invalid={!!fieldErrors.periodKey}
                                onChange={(e) =>
                                    changeField('periodKey', e.target.value)
                                }
                            />
                            <small className="master-field-error">
                                {fieldErrors.periodKey}
                            </small>
                        </label>

                        <label>
                            Siguiente número *
                            <input
                                type="number"
                                min={1}
                                step={1}
                                value={form.nextValue}
                                disabled={editingId != null || busy}
                                aria-invalid={!!fieldErrors.nextValue}
                                onChange={(e) =>
                                    changeField('nextValue', e.target.value)
                                }
                            />
                            {editingId != null ? (
                                <small className="master-hint">
                                    Para modificar el contador usá la acción Ajustar.
                                </small>
                            ) : (
                                <small className="master-field-error">
                                    {fieldErrors.nextValue}
                                </small>
                            )}
                        </label>
                    </div>

                    <div className="master-preview">
                        <span>Vista previa del próximo número:</span>
                        <code>
                            {formatPreview(form.prefix, form.nextValue, form.padding)}
                        </code>
                    </div>

                    <label className="master-checkbox">
                        <input
                            type="checkbox"
                            checked={form.isActive}
                            disabled={busy}
                            onChange={(e) => changeField('isActive', e.target.checked)}
                        />
                        Secuencia activa
                    </label>

                    <div className="master-actions">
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
                    <h2>Ajustar siguiente número — {adjustTarget.documentType}</h2>

                    {adjustError && (
                        <div className="master-error" role="alert">
                            {adjustError}
                        </div>
                    )}

                    <div className="master-form-grid">
                        <label>
                            Tipo de documento
                            <input value={adjustTarget.documentType} disabled />
                        </label>

                        <label>
                            Establecimiento
                            <input
                                value={establishmentLabel(adjustTarget.establishmentId)}
                                disabled
                            />
                        </label>

                        <label>
                            Siguiente número actual
                            <input
                                value={`${adjustTarget.nextValue} (${formatPreview(
                                    adjustTarget.prefix,
                                    adjustTarget.nextValue,
                                    adjustTarget.padding
                                )})`}
                                disabled
                            />
                        </label>

                        <label>
                            Nuevo siguiente número *
                            <input
                                type="number"
                                min={1}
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
                                Debe ser mayor o igual a 1.
                            </small>
                        </label>
                    </div>

                    <div className="master-preview">
                        <span>Nueva vista previa:</span>
                        <code>
                            {formatPreview(
                                adjustTarget.prefix,
                                adjustValue,
                                adjustTarget.padding
                            )}
                        </code>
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
                        <h2>Detalle de secuencia #{detailItem.id}</h2>
                        <button type="button" onClick={() => setDetailItem(null)}>
                            Cerrar
                        </button>
                    </div>

                    <div className="master-detail-grid">
                        <div className="master-detail-item">
                            <span>Tipo de documento</span>
                            <strong>{detailItem.documentType}</strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Establecimiento</span>
                            <strong>
                                {establishmentLabel(detailItem.establishmentId)}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Prefijo / Relleno</span>
                            <strong className="master-mono">
                                {detailItem.prefix} ({detailItem.padding} dígitos)
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Próximo número formateado</span>
                            <strong className="master-mono">
                                {formatPreview(
                                    detailItem.prefix,
                                    detailItem.nextValue,
                                    detailItem.padding
                                )}{' '}
                                ({detailItem.nextValue})
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Política de reinicio</span>
                            <strong>
                                {RESET_POLICY_LABELS[detailItem.resetPolicy] ??
                                    detailItem.resetPolicy}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Clave de período</span>
                            <strong className="master-mono">
                                {detailItem.periodKey || '—'}
                            </strong>
                        </div>

                        <div className="master-detail-item">
                            <span>Estado</span>
                            <strong>
                                {detailItem.isActive ? 'Activo' : 'Inactivo'}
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
                    aria-label="Buscar secuencias de documentos"
                    placeholder="Buscar por tipo, prefijo, período o política..."
                    value={searchInput}
                    onChange={(e) => setSearchInput(e.target.value)}
                />

                <button type="submit">Buscar</button>

                <select
                    aria-label="Estado"
                    value={status}
                    onChange={(e) => {
                        setPage(0);
                        setStatus(e.target.value as RecordStatus);
                    }}
                >
                    <option value="ALL">Todos los estados</option>
                    <option value="ACTIVE">Activos</option>
                    <option value="INACTIVE">Inactivos</option>
                </select>

                <select
                    aria-label="Ordenar por"
                    value={sort}
                    onChange={(e) => {
                        setPage(0);
                        setSort(e.target.value);
                    }}
                >
                    <option value="id">ID</option>
                    <option value="document_type">Tipo de documento</option>
                    <option value="prefix">Prefijo</option>
                    <option value="period_key">Período</option>
                    <option value="reset_policy">Política</option>
                    <option value="next_value">Siguiente número</option>
                    <option value="is_active">Estado</option>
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
                            <th>Tipo de documento</th>
                            <th>Establecimiento</th>
                            <th>Formato próximo</th>
                            <th>Política</th>
                            <th>Período</th>
                            <th>Estado</th>
                            <th>Acciones</th>
                        </tr>
                    </thead>

                    <tbody>
                        {loading ? (
                            <tr>
                                <td colSpan={7}>
                                    Cargando secuencias de documentos...
                                </td>
                            </tr>
                        ) : !data ? (
                            <tr>
                                <td colSpan={7}>No se pudo cargar el listado.</td>
                            </tr>
                        ) : data.content.length === 0 ? (
                            <tr>
                                <td colSpan={7}>
                                    No se encontraron secuencias de documentos.
                                </td>
                            </tr>
                        ) : (
                            data.content.map((item) => (
                                <tr key={item.id}>
                                    <td>{item.documentType}</td>
                                    <td>
                                        {establishmentLabel(item.establishmentId)}
                                    </td>
                                    <td className="master-mono">
                                        {formatPreview(
                                            item.prefix,
                                            item.nextValue,
                                            item.padding
                                        )}
                                    </td>
                                    <td>
                                        {RESET_POLICY_LABELS[item.resetPolicy] ??
                                            item.resetPolicy}
                                    </td>
                                    <td className="master-mono">
                                        {item.periodKey || '—'}
                                    </td>
                                    <td>
                                        <span
                                            className={
                                                item.isActive
                                                    ? 'master-status active'
                                                    : 'master-status inactive'
                                            }
                                        >
                                            {item.isActive ? 'Activo' : 'Inactivo'}
                                        </span>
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

                                            <button
                                                type="button"
                                                disabled={!canUpdate || busy || panelOpen}
                                                onClick={() => handleStatus(item)}
                                            >
                                                {item.isActive
                                                    ? 'Inactivar'
                                                    : 'Activar'}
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
