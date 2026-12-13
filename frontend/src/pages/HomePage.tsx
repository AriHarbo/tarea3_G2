interface HomePageProps {
  displayName: string;
  companyName: string;
  isFallback: boolean;
}

/** Landing screen after the session is loaded. */
export function HomePage({ displayName, companyName, isFallback }: HomePageProps) {
  const firstName = displayName.split(' ')[0] || displayName;

  return (
    <section>
      <div className="welcome-header">
        <div>
          <h1>Bienvenido, {firstName}</h1>
          <p className="welcome-sub">
            <span>
              {companyName} · maestros de configuración y contabilidad
            </span>
            {isFallback && <span className="badge-inactive">Modo desarrollo</span>}
          </p>
        </div>
      </div>

      <div className="hero-banner">
        <span className="hero-banner-meta">Tarea 3 · Grupo 2</span>
        <h2>Configuración y contabilidad</h2>
        <p>
          Selecciona una tabla en el menú lateral para consultar, crear, editar o cambiar su estado. Las
          acciones visibles dependen de los permisos leídos del token.
        </p>
      </div>
    </section>
  );
}
