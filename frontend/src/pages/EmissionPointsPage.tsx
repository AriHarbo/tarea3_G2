
import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { emissionPointsApi } from '../api/emissionPointsApi';
import { establishmentsApi } from '../api/establishmentsApi';
import { ApiError } from '../api/apiClient';
import type {
    PageResponse,
    RecordStatus,
    SortDirection,
} from '../api/types';
import type { Establishment } from '../features/establishments/types';
import type {
    EmissionPoint,
    EmissionPointInput,
} from '../features/emissionPoints/types';

interface Props {
    permissions: string[];
}

type FieldErrors = Partial<
    Record<keyof EmissionPointInput, string>
>;

const EMPTY_FORM: EmissionPointInput = {
    establishmentId: '',
    code: '',
    name: '',
};

const PAGE_SIZE = 10;

function validate(data: EmissionPointInput): FieldErrors {
    const errors: FieldErrors = {};

    if (!data.establishmentId) {
        errors.establishmentId = 'Seleccioná un establecimiento.';
    }

    if (!/^[0-9]{3}$/.test(data.code.trim()) || data.code.trim() === '000') {
        errors.code = 'Ingresá un código entre 001 y 999.';
    }

    if (!data.name.trim() || data.name.trim().length > 100) {
        errors.name = 'Ingresá un nombre de hasta 100 caracteres.';
    }

    return errors;
}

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
            return 'El código ya existe en este establecimiento.';
        }

        return error.message;
    }

    return 'No se pudo completar la operación.';
}

export function EmissionPointsPage({ permissions }: Props) {
    const prefix = 'configuration.emission_points';

    const canCreate = permissions.includes(`${prefix}.create`);
    const canUpdate = permissions.includes(`${prefix}.update`);
    const canDelete = permissions.includes(`${prefix}.delete`);

    const canReadEstablishments = permissions.includes(
        'configuration.establishments.read'
    );

    const [data, setData] =
        useState<PageResponse<EmissionPoint> | null>(null);

    const [establishments, setEstablishments] =
        useState<Establishment[]>([]);

    const [referencesLoading, setReferencesLoading] = useState(true);
    const [referencesError, setReferencesError] = useState('');

    const [page, setPage] = useState(0);
    const [searchInput, setSearchInput] = useState('');
    const [search, setSearch] = useState('');
    const [status, setStatus] = useState<RecordStatus>('ALL');
    const [sort, setSort] = useState('code');
    const [direction, setDirection] = useState<SortDirection>('ASC');
    const [establishmentFilter, setEstablishmentFilter] = useState('');
    const [revision, setRevision] = useState(0);

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [formOpen, setFormOpen] = useState(false);
    const [editingId, setEditingId] = useState<string | null>(null);
    const [form, setForm] = useState<EmissionPointInput>(EMPTY_FORM);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [formError, setFormError] = useState('');

    /** Loads establishments for reference selection and labels. */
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

    /** Loads the current page using server-side filters. */
    useEffect(() => {
        let active = true;

        setLoading(true);
        setError('');

        emissionPointsApi.list({
            page,
            size: PAGE_SIZE,
            search,
            status,
            sort,
            direction,
            establishmentId: establishmentFilter || undefined,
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
    }, [
        page,
        search,
        status,
        sort,
        direction,
        establishmentFilter,
        revision,
    ]);

    const activeEstablishments = establishments.filter(
        (item) => item.isActive
    );

    const canSelectEstablishment =
        canReadEstablishments &&
        !referencesLoading &&
        !referencesError;

    function establishmentName(id: string): string {
        const item = establishments.find(
            (establishment) => establishment.id === id
        );

        return item
            ? `${item.code} - ${item.name}`
            : id;
    }

    function refresh() {
        setRevision((previous) => previous + 1);
    }

    function openCreate() {
        if (!canCreate || !canSelectEstablishment) return;

        setEditingId(null);

        setForm({
            ...EMPTY_FORM,
            establishmentId: activeEstablishments.some(
                (item) => item.id === establishmentFilter
            ) ? establishmentFilter : '',
        });

        setFieldErrors({});
        setFormError('');
        setFormOpen(true);
    }

    function openEdit(item: EmissionPoint) {
        if (!canUpdate) return;

        setEditingId(item.id);

        setForm({
            establishmentId: item.establishmentId,
            code: item.code,
            name: item.name,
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

    function changeField<K extends keyof EmissionPointInput>(
        field: K,
        value: EmissionPointInput[K]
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

    /** Creates or updates an emission point. */
    async function handleSave(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (busy || (editingId ? !canUpdate : !canCreate)) {
            return;
        }

        if (!editingId && !canSelectEstablishment) return;

        const errors = validate(form);

        if (
            canSelectEstablishment &&
            !activeEstablishments.some(
                (item) => item.id === form.establishmentId
            )
        ) {
            errors.establishmentId =
                'El establecimiento debe estar activo.';
        }

        setFieldErrors(errors);
        setFormError('');

        if (Object.keys(errors).length > 0) return;

        setBusy(true);
        setSuccess('');

        const payload: EmissionPointInput = {
            establishmentId: form.establishmentId,
            code: form.code.trim(),
            name: form.name.trim(),
        };

        try {
            if (editingId) {
                await emissionPointsApi.update(editingId, payload);
                setSuccess('Punto de emisión actualizado correctamente.');
            } else {
                await emissionPointsApi.create(payload);
                setSuccess('Punto de emisión creado correctamente.');
                setPage(0);
            }

            closeForm();
            refresh();
        } catch (err: unknown) {
            if (err instanceof ApiError && err.status === 409) {
                setFieldErrors({
                    code: 'El código ya existe en este establecimiento.',
                });
            } else {
                setFormError(errorMessage(err));

                if (err instanceof ApiError && err.errors) {
                    const errors: FieldErrors = {};

                    for (const field of [
                        'establishmentId',
                        'code',
                        'name',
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

    /** Activates or inactivates an emission point. */
    async function handleStatus(item: EmissionPoint) {
        if (!canUpdate || busy) return;

        const nextStatus = !item.isActive;
        const action = nextStatus ? 'activar' : 'inactivar';

        if (!window.confirm(`¿Deseás ${action} ${item.name}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await emissionPointsApi.changeStatus(item.id, nextStatus);
            setSuccess('Estado actualizado correctamente.');
            refresh();
        } catch (err: unknown) {
            setError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    /** Performs a logical deletion. */
    async function handleDelete(item: EmissionPoint) {
        if (!canDelete || busy) return;

        if (!window.confirm(`¿Deseás dar de baja ${item.name}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await emissionPointsApi.remove(item.id);
            setSuccess('Punto de emisión dado de baja correctamente.');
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
                    <h1>Puntos de emisión</h1>
                    <p>Administración de puntos de emisión por establecimiento.</p>
                </div>

                <button
                    type="button"
                    className="master-primary"
                    disabled={
                        !canCreate ||
                        busy ||
                        formOpen ||
                        !canSelectEstablishment ||
                        activeEstablishments.length === 0
                    }
                    onClick={openCreate}
                >
                    + Nuevo punto de emisión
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
                    {referencesError} No se pueden seleccionar nuevos establecimientos.
                </div>
            )}

            {canSelectEstablishment && activeEstablishments.length === 0 && (
                <p>No hay establecimientos activos disponibles para crear puntos de emisión.</p>
            )}

            {formOpen && (
                <form
                    className="master-form"
                    onSubmit={handleSave}
                    noValidate
                >
                    <h2>
                        {editingId
                            ? 'Editar punto de emisión'
                            : 'Nuevo punto de emisión'}
                    </h2>

                    {formError && (
                        <div className="master-error" role="alert">
                            {formError}
                        </div>
                    )}

                    <div className="master-form-grid">
                        <label>
                            Establecimiento *

                            <select
                                value={form.establishmentId}
                                disabled={!canSelectEstablishment || busy}
                                aria-invalid={!!fieldErrors.establishmentId}
                                onChange={(e) =>
                                    changeField('establishmentId', e.target.value)
                                }
                            >
                                <option value="">Seleccionar establecimiento</option>

                                {form.establishmentId &&
                                    !activeEstablishments.some(
                                        (item) => item.id === form.establishmentId
                                    ) && (
                                        <option value={form.establishmentId} disabled>
                                            {establishmentName(form.establishmentId)}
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
                            Código *
                            <input
                                value={form.code}
                                maxLength={3}
                                inputMode="numeric"
                                placeholder="001"
                                aria-invalid={!!fieldErrors.code}
                                onChange={(e) => changeField('code', e.target.value)}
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
                                onChange={(e) => changeField('name', e.target.value)}
                            />

                            <small className="master-field-error">
                                {fieldErrors.name}
                            </small>
                        </label>
                    </div>

                    <div className="master-actions">
                        <button
                            type="submit"
                            className="master-primary"
                            disabled={busy || (editingId ? !canUpdate : !canCreate)}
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

            <form
                className="master-toolbar"
                onSubmit={(event) => {
                    event.preventDefault();
                    setPage(0);
                    setSearch(searchInput.trim());
                }}
            >
                <input
                    aria-label="Buscar puntos de emisión"
                    placeholder="Buscar por código o nombre..."
                    value={searchInput}
                    onChange={(e) => setSearchInput(e.target.value)}
                />

                <button type="submit">Buscar</button>

                <select
                    aria-label="Filtrar por establecimiento"
                    value={establishmentFilter}
                    disabled={!canSelectEstablishment}
                    onChange={(e) => {
                        setPage(0);
                        setEstablishmentFilter(e.target.value);
                    }}
                >
                    <option value="">Todos los establecimientos</option>

                    {establishments.map((item) => (
                        <option key={item.id} value={item.id}>
                            {item.code} - {item.name}
                        </option>
                    ))}
                </select>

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
                        <th>Establecimiento</th>
                        <th>Estado</th>
                        <th>Acciones</th>
                    </tr>
                    </thead>

                    <tbody>
                    {loading ? (
                        <tr>
                            <td colSpan={5}>Cargando puntos de emisión...</td>
                        </tr>
                    ) : !data ? (
                        <tr>
                            <td colSpan={5}>No se pudo cargar el listado.</td>
                        </tr>
                    ) : data.content.length === 0 ? (
                        <tr>
                            <td colSpan={5}>No se encontraron puntos de emisión.</td>
                        </tr>
                    ) : (
                        data.content.map((item) => (
                            <tr key={item.id}>
                                <td>{item.code}</td>
                                <td>{item.name}</td>
                                <td>{establishmentName(item.establishmentId)}</td>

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
                                            {item.isActive ? 'Inactivar' : 'Activar'}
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
