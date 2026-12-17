
import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { establishmentsApi } from '../api/establishmentsApi';
import { ApiError } from '../api/apiClient';
import type {
    PageResponse,
    RecordStatus,
    SortDirection,
} from '../api/types';
import type {
    Establishment,
    EstablishmentInput,
} from '../features/establishments/types';

interface Props {
    permissions: string[];
}

type FieldErrors = Partial<
    Record<keyof EstablishmentInput, string>
>;

const EMPTY_FORM: EstablishmentInput = {
    code: '',
    name: '',
    address: '',
    phone: '',
    isMain: false,
};

const PAGE_SIZE = 10;

function validate(data: EstablishmentInput): FieldErrors {
    const errors: FieldErrors = {};

    if (!/^[0-9]{3}$/.test(data.code.trim()) || data.code.trim() === '000') {
        errors.code = 'Ingresá un código entre 001 y 999.';
    }

    if (!data.name.trim() || data.name.trim().length > 150) {
        errors.name = 'Ingresá un nombre de hasta 150 caracteres.';
    }

    if (!data.address.trim()) {
        errors.address = 'La dirección es obligatoria.';
    }

    if (data.phone.trim().length > 20) {
        errors.phone = 'El teléfono no puede superar los 20 caracteres.';
    }

    return errors;
}

function errorMessage(error: unknown): string {
    if (error instanceof ApiError) {
        if (error.status === 401) return 'La sesión no es válida.';
        if (error.status === 403) return 'No tenés permisos para esta operación.';
        if (error.status === 404) return 'El registro no está disponible.';
        if (error.status === 409) return 'El código ya existe.';
        return error.message;
    }

    return 'No se pudo completar la operación.';
}

export function EstablishmentsPage({ permissions }: Props) {
    const prefix = 'configuration.establishments';

    const canCreate = permissions.includes(`${prefix}.create`);
    const canUpdate = permissions.includes(`${prefix}.update`);
    const canDelete = permissions.includes(`${prefix}.delete`);

    const [data, setData] =
        useState<PageResponse<Establishment> | null>(null);

    const [page, setPage] = useState(0);
    const [searchInput, setSearchInput] = useState('');
    const [search, setSearch] = useState('');
    const [status, setStatus] = useState<RecordStatus>('ALL');
    const [sort, setSort] = useState('code');
    const [direction, setDirection] = useState<SortDirection>('ASC');
    const [revision, setRevision] = useState(0);

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [formOpen, setFormOpen] = useState(false);
    const [editingId, setEditingId] = useState<string | null>(null);
    const [form, setForm] = useState<EstablishmentInput>(EMPTY_FORM);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [formError, setFormError] = useState('');

    /** Loads the current page using server-side filters. */
    useEffect(() => {
        let active = true;

        setLoading(true);
        setError('');

        establishmentsApi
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

    function refresh() {
        setRevision((previous) => previous + 1);
    }

    function openCreate() {
        if (!canCreate) return;

        setEditingId(null);
        setForm({ ...EMPTY_FORM });
        setFieldErrors({});
        setFormError('');
        setFormOpen(true);
    }

    function openEdit(item: Establishment) {
        if (!canUpdate) return;

        setEditingId(item.id);

        setForm({
            code: item.code,
            name: item.name,
            address: item.address,
            phone: item.phone ?? '',
            isMain: item.isMain,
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

    function changeField<K extends keyof EstablishmentInput>(
        field: K,
        value: EstablishmentInput[K]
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

    /** Creates or updates an establishment. */
    async function handleSave(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        if (busy || (editingId ? !canUpdate : !canCreate)) {
            return;
        }

        const errors = validate(form);
        setFieldErrors(errors);
        setFormError('');

        if (Object.keys(errors).length > 0) return;

        setBusy(true);
        setSuccess('');

        const payload: EstablishmentInput = {
            code: form.code.trim(),
            name: form.name.trim(),
            address: form.address.trim(),
            phone: form.phone.trim(),
            isMain: form.isMain,
        };

        try {
            if (editingId) {
                await establishmentsApi.update(editingId, payload);
                setSuccess('Establecimiento actualizado correctamente.');
            } else {
                await establishmentsApi.create(payload);
                setSuccess('Establecimiento creado correctamente.');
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
                        'code',
                        'name',
                        'address',
                        'phone',
                        'isMain',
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

    /** Activates or inactivates an establishment. */
    async function handleStatus(item: Establishment) {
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
            await establishmentsApi.changeStatus(item.id, nextStatus);
            setSuccess('Estado actualizado correctamente.');
            refresh();
        } catch (err: unknown) {
            setError(errorMessage(err));
        } finally {
            setBusy(false);
        }
    }

    /** Performs a logical deletion. */
    async function handleDelete(item: Establishment) {
        if (!canDelete || busy) return;

        if (!window.confirm(`¿Deseás dar de baja ${item.name}?`)) {
            return;
        }

        setBusy(true);
        setError('');
        setSuccess('');

        try {
            await establishmentsApi.remove(item.id);
            setSuccess('Establecimiento dado de baja correctamente.');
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
                    <h1>Establecimientos</h1>
                    <p>Administración de establecimientos de la empresa.</p>
                </div>

                <button
                    type="button"
                    className="master-primary"
                    disabled={!canCreate || busy || formOpen}
                    onClick={openCreate}
                >
                    + Nuevo establecimiento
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

            {formOpen && (
                <form
                    className="master-form"
                    onSubmit={handleSave}
                    noValidate
                >
                    <h2>
                        {editingId
                            ? 'Editar establecimiento'
                            : 'Nuevo establecimiento'}
                    </h2>

                    {formError && (
                        <div className="master-error" role="alert">
                            {formError}
                        </div>
                    )}

                    <div className="master-form-grid">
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
                                maxLength={150}
                                aria-invalid={!!fieldErrors.name}
                                onChange={(e) => changeField('name', e.target.value)}
                            />
                            <small className="master-field-error">
                                {fieldErrors.name}
                            </small>
                        </label>

                        <label>
                            Dirección *
                            <input
                                value={form.address}
                                aria-invalid={!!fieldErrors.address}
                                onChange={(e) => changeField('address', e.target.value)}
                            />
                            <small className="master-field-error">
                                {fieldErrors.address}
                            </small>
                        </label>

                        <label>
                            Teléfono
                            <input
                                type="tel"
                                value={form.phone}
                                maxLength={20}
                                aria-invalid={!!fieldErrors.phone}
                                onChange={(e) => changeField('phone', e.target.value)}
                            />
                            <small className="master-field-error">
                                {fieldErrors.phone}
                            </small>
                        </label>
                    </div>

                    <label className="master-checkbox">
                        <input
                            type="checkbox"
                            checked={form.isMain}
                            onChange={(e) => changeField('isMain', e.target.checked)}
                        />
                        Establecimiento matriz
                    </label>

                    <small className="master-field-error">
                        {fieldErrors.isMain}
                    </small>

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
                    aria-label="Buscar establecimientos"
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
                        <th>Dirección</th>
                        <th>Teléfono</th>
                        <th>Matriz</th>
                        <th>Estado</th>
                        <th>Acciones</th>
                    </tr>
                    </thead>

                    <tbody>
                    {loading ? (
                        <tr>
                            <td colSpan={7}>Cargando establecimientos...</td>
                        </tr>
                    ) : !data ? (
                        <tr>
                            <td colSpan={7}>No se pudo cargar el listado.</td>
                        </tr>
                    ) : data.content.length === 0 ? (
                        <tr>
                            <td colSpan={7}>No se encontraron establecimientos.</td>
                        </tr>
                    ) : (
                        data.content.map((item) => (
                            <tr key={item.id}>
                                <td>{item.code}</td>
                                <td>{item.name}</td>
                                <td>{item.address}</td>
                                <td>{item.phone || '—'}</td>
                                <td>{item.isMain ? 'Sí' : 'No'}</td>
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
        <span>
          Total: {data?.totalElements ?? 0} registros
        </span>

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
