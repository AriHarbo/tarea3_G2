
import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { posTerminalsApi } from '../api/posTerminalsApi';
import { emissionPointsApi } from '../api/emissionPointsApi';
import { ApiError } from '../api/apiClient';
import type {
    PageResponse,
    SortDirection,
} from '../api/types';
import type { EmissionPoint } from '../features/emissionPoints/types';
import type {
    PosTerminal,
    PosTerminalInput,
    PosTerminalStatus,
} from '../features/posTerminals/types';

interface Props {
    permissions: string[];
}

type StatusFilter = 'ALL' | PosTerminalStatus;

type FieldErrors = Partial<
    Record<keyof PosTerminalInput, string>
>;

// Empty form used when creating; editing fills it from the selected row.
const EMPTY_FORM: PosTerminalInput = {
    emissionPointId: '',
    code: '',
    name: '',
    status: 'ACTIVE',
};

const PAGE_SIZE = 10;

// Spanish labels for the states shown in the table and the select.
const STATUS_LABELS: Record<PosTerminalStatus, string> = {
    ACTIVE: 'Activo',
    INACTIVE: 'Inactivo',
    MAINTENANCE: 'Mantenimiento',
};

// Client-side checks that mirror the backend rules, so the user gets feedback before the request.
function validate(data: PosTerminalInput): FieldErrors {
    const errors: FieldErrors = {};

    if (!data.emissionPointId) {
        errors.emissionPointId = 'Seleccioná un punto de emisión.';
    }

    if (!data.code.trim() || data.code.trim().length > 20) {
        errors.code = 'Ingresá un código de hasta 20 caracteres.';
    }

    if (!data.name.trim() || data.name.trim().length > 100) {
        errors.name = 'Ingresá un nombre de hasta 100 caracteres.';
    }

    if (!data.status) {
        errors.status = 'Seleccioná un estado.';
    }

    return errors;
}

// Maps API errors to short Spanish messages for the UI.
function errorMessage(error: unknown): string {
    if (error instanceof ApiError) {
        if (error.status === 401) {
            return 'La sesión no es válida.';
        }

        if (error.status === 403) {
            return 'No tenés permisos para esta operación.';
        }

        if (error.status === 404) {
            return 'El registro no está disponible.';
        }

        if (error.status === 409) {
            return 'El código ya existe.';
        }

        return error.message;
    }

    return 'No se pudo completar la operación.';
}

export function PosTerminalsPage({ permissions }: Props) {
    const prefix = 'configuration.pos_terminals';

    const canCreate = permissions.includes(`${prefix}.create`);
    const canUpdate = permissions.includes(`${prefix}.update`);
    const canDelete = permissions.includes(`${prefix}.delete`);

    const canReadEmissionPoints = permissions.includes(
        'configuration.emission_points.read'
    );

    const [data, setData] =
        useState<PageResponse<PosTerminal> | null>(null);

    const [emissionPoints, setEmissionPoints] =
        useState<EmissionPoint[]>([]);

    const [referencesLoading, setReferencesLoading] = useState(true);
    const [referencesError, setReferencesError] = useState('');

    const [page, setPage] = useState(0);
    const [searchInput, setSearchInput] = useState('');
    const [search, setSearch] = useState('');
    const [status, setStatus] = useState<StatusFilter>('ALL');
    const [sort, setSort] = useState('code');
    const [direction, setDirection] = useState<SortDirection>('ASC');
    const [revision, setRevision] = useState(0);

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [formOpen, setFormOpen] = useState(false);
    const [editingId, setEditingId] = useState<string | null>(null);
    const [form, setForm] = useState<PosTerminalInput>(EMPTY_FORM);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [formError, setFormError] = useState('');

    // Loads every emission point so the select and the labels can resolve the id.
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

        // Walks the pages until the whole catalog is loaded, since the select needs all of it.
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

    // Loads the current page with the server-side filters.
    useEffect(() => {
        let active = true;

        setLoading(true);
        setError('');

        posTerminalsApi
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

                // Deleting the last row of the last page leaves us past the end; step back once.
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

    const activeEmissionPoints = emissionPoints.filter(
        (item) => item.isActive
    );

    const canSelectEmissionPoint =
        canReadEmissionPoints &&
        !referencesLoading &&
        !referencesError;

    function emissionPointName(id: string): string {
        const item = emissionPoints.find(
            (emissionPoint) => emissionPoint.id === id
        );

        return item ? `${item.code} - ${item.name}` : id;
    }

    function refresh() {
        setRevision((previous) => previous + 1);
    }

    function openCreate() {
        if (!canCreate || !canSelectEmissionPoint) return;

        setEditingId(null);
        setForm({ ...EMPTY_FORM });
        setFieldErrors({});
        setFormError('');
        setFormOpen(true);
    }

    function openEdit(item: PosTerminal) {
        if (!canUpdate) return;

        setEditingId(item.id);

        setForm({
            emissionPointId: item.emissionPointId,
            code: item.code,
            name: item.name,
            status: item.status,
        });

        setFieldErrors({});
        setFormError('');
        setFormOpen(true);
    }

    function closeForm() {
        setFormOpen(false);
        setEditingId(null);
        setFieldErrors({});
        setFormError('');
    }

    function changeField<K extends keyof PosTerminalInput>(
        field: K,
        value: PosTerminalInput[K]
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

    // Creates or updates a POS terminal from the form.
    async function handleSave(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (busy || (editingId ? !canUpdate : !canCreate)) {
            return;
        }

        if (!editingId && !canSelectEmissionPoint) return;

        const errors = validate(form);

        if (
            canSelectEmissionPoint &&
            !activeEmissionPoints.some(
                (item) => item.id === form.emissionPointId
            )
        ) {
            errors.emissionPointId =
                'El punto de emisión debe estar activo.';
        }

        setFieldErrors(errors);
        setFormError('');

        if (Object.keys(errors).length > 0) return;

        setBusy(true);
        setSuccess('');

        const payload: PosTerminalInput = {
            emissionPointId: form.emissionPointId,
            code: form.code.trim(),
            name: form.name.trim(),
            status: form.status,
        };

        try {
            if (editingId) {
                await posTerminalsApi.update(editingId, payload);
                setSuccess('Punto de venta actualizado correctamente.');
            } else {
                await posTerminalsApi.create(payload);
                setSuccess('Punto de venta creado correctamente.');
                setPage(0);
            }

            closeForm();
            refresh();
        } catch (err: unknown) {
            if (err instanceof ApiError && err.status === 409) {
                setFieldErrors({ code: 'El código ya existe.' });
            } else {
                setFormError(errorMessage(err));

                if (err instanceof ApiError && err.errors) {
                    const errors: FieldErrors = {};

                    for (const field of [
                        'emissionPointId',
                        'code',
                        'name',
                        'status',
                    ] as const) {
                        const message = err.errors[field]?.[0];

                        if (message) errors[field] = message;
                    }

                    setFieldErrors(errors);
                }
            }
        } finally {
            setBusy(false);
        }
    }

    // Flips a terminal between active and inactive.
    async function handleStatus(item: PosTerminal) {
        if (!canUpdate || busy) return;

        const nextStatus = item.status !== 'ACTIVE';
        const action = nextStatus ? 'activar' : 'inactivar';

        if (!window.confirm(`¿Deseás ${action} ${item.name}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await posTerminalsApi.changeStatus(item.id, nextStatus);
            setSuccess('Estado actualizado correctamente.');
            refresh();
        } catch (err: unknown) {
            setError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    // Logical delete: the backend keeps the row, it just stops showing here.
    async function handleDelete(item: PosTerminal) {
        if (!canDelete || busy) return;

        if (!window.confirm(`¿Deseás dar de baja ${item.name}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await posTerminalsApi.remove(item.id);
            setSuccess('Punto de venta dado de baja correctamente.');
            refresh();
        } catch (err: unknown) {
            setError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    const totalPages = data?.totalPages ?? 0;

    return (
        <section className="master-page">
            <header className="master-header">
                <div>
                    <h1>Puntos de venta</h1>
                    <p>Administración de terminales POS por punto de emisión.</p>
                </div>

                <button
                    type="button"
                    className="master-primary"
                    disabled={
                        !canCreate ||
                        busy ||
                        formOpen ||
                        !canSelectEmissionPoint ||
                        activeEmissionPoints.length === 0
                    }
                    onClick={openCreate}
                >
                    + Nuevo punto de venta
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
                    {referencesError} No se pueden seleccionar puntos de emisión.
                </div>
            )}

            {canSelectEmissionPoint && activeEmissionPoints.length === 0 && (
                <p>
                    No hay puntos de emisión activos disponibles para crear
                    puntos de venta.
                </p>
            )}

            {/* Create / edit form, only when the user opens it. */}
            {formOpen && (
                <form
                    className="master-form"
                    onSubmit={handleSave}
                    noValidate
                >
                    <h2>
                        {editingId
                            ? 'Editar punto de venta'
                            : 'Nuevo punto de venta'}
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
                                    changeField(
                                        'emissionPointId',
                                        e.target.value
                                    )
                                }
                            >
                                <option value="">
                                    Seleccionar punto de emisión
                                </option>

                                {form.emissionPointId &&
                                    !activeEmissionPoints.some(
                                        (item) =>
                                            item.id === form.emissionPointId
                                    ) && (
                                        <option value={form.emissionPointId} disabled>
                                            {emissionPointName(form.emissionPointId)}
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
                            Código *
                            <input
                                value={form.code}
                                maxLength={20}
                                aria-invalid={!!fieldErrors.code}
                                onChange={(e) =>
                                    changeField('code', e.target.value)
                                }
                            />

                            <small className="master-field-error">
                                {fieldErrors.code}
                            </small>
                        </label>

                        <label>
                            Nombre *
                            <input
                                value={form.name}
                                maxLength={100}
                                aria-invalid={!!fieldErrors.name}
                                onChange={(e) =>
                                    changeField('name', e.target.value)
                                }
                            />

                            <small className="master-field-error">
                                {fieldErrors.name}
                            </small>
                        </label>

                        <label>
                            Estado *
                            <select
                                value={form.status}
                                aria-invalid={!!fieldErrors.status}
                                onChange={(e) =>
                                    changeField(
                                        'status',
                                        e.target.value as PosTerminalStatus
                                    )
                                }
                            >
                                <option value="ACTIVE">Activo</option>
                                <option value="INACTIVE">Inactivo</option>
                                <option value="MAINTENANCE">
                                    Mantenimiento
                                </option>
                            </select>

                            <small className="master-field-error">
                                {fieldErrors.status}
                            </small>
                        </label>
                    </div>

                    <div className="master-actions">
                        <button
                            type="submit"
                            className="master-primary"
                            disabled={
                                busy || (editingId ? !canUpdate : !canCreate)
                            }
                        >
                            {busy ? 'Guardando...' : 'Guardar'}
                        </button>

                        <button
                            type="button"
                            disabled={busy}
                            onClick={closeForm}
                        >
                            Cancelar
                        </button>
                    </div>
                </form>
            )}

            {/* Search, status and sort controls. */}
            <form
                className="master-toolbar"
                onSubmit={(event) => {
                    event.preventDefault();
                    setPage(0);
                    setSearch(searchInput.trim());
                }}
            >
                <input
                    aria-label="Buscar puntos de venta"
                    placeholder="Buscar por código o nombre..."
                    value={searchInput}
                    onChange={(e) => setSearchInput(e.target.value)}
                />

                <button type="submit">Buscar</button>

                <select
                    aria-label="Estado"
                    value={status}
                    onChange={(e) => {
                        setPage(0);
                        setStatus(e.target.value as StatusFilter);
                    }}
                >
                    <option value="ALL">Todos los estados</option>
                    <option value="ACTIVE">Activos</option>
                    <option value="INACTIVE">Inactivos</option>
                    <option value="MAINTENANCE">Mantenimiento</option>
                </select>

                <select
                    aria-label="Ordenar por"
                    value={sort}
                    onChange={(e) => {
                        setPage(0);
                        setSort(e.target.value);
                    }}
                >
                    <option value="code">Código</option>
                    <option value="name">Nombre</option>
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
                        <th>Código</th>
                        <th>Nombre</th>
                        <th>Punto de emisión</th>
                        <th>Estado</th>
                        <th>Acciones</th>
                    </tr>
                    </thead>

                    <tbody>
                    {loading ? (
                        <tr>
                            <td colSpan={5}>Cargando puntos de venta...</td>
                        </tr>
                    ) : !data ? (
                        <tr>
                            <td colSpan={5}>No se pudo cargar el listado.</td>
                        </tr>
                    ) : data.content.length === 0 ? (
                        <tr>
                            <td colSpan={5}>No se encontraron puntos de venta.</td>
                        </tr>
                    ) : (
                        data.content.map((item) => (
                            <tr key={item.id}>
                                <td>{item.code}</td>
                                <td>{item.name}</td>
                                <td>{emissionPointName(item.emissionPointId)}</td>

                                <td>
                    <span
                        className={`master-status ${item.status.toLowerCase()}`}
                    >
                      {STATUS_LABELS[item.status]}
                    </span>
                                </td>

                                <td>
                                    <div className="master-actions">
                                        <button
                                            type="button"
                                            disabled={!canUpdate || busy || formOpen}
                                            onClick={() => openEdit(item)}
                                        >
                                            Editar
                                        </button>

                                        <button
                                            type="button"
                                            disabled={!canUpdate || busy || formOpen}
                                            onClick={() => handleStatus(item)}
                                        >
                                            {item.status === 'ACTIVE'
                                                ? 'Inactivar'
                                                : 'Activar'}
                                        </button>

                                        <button
                                            type="button"
                                            className="master-danger"
                                            disabled={!canDelete || busy || formOpen}
                                            onClick={() => handleDelete(item)}
                                        >
                                            Dar de baja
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
