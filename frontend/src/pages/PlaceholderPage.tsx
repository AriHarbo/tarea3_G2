import { Settings2 } from 'lucide-react';

interface PlaceholderPageProps {
  title: string;
  description?: string;
}

/** Temporary screen for a resource that is not implemented yet. */
export function PlaceholderPage({ title, description }: PlaceholderPageProps) {
  return (
    <section>
      <div className="page-header">
        <div>
          <h1>{title}</h1>
          <p>{description ?? 'Pantalla en construcción.'}</p>
        </div>
      </div>

      <div className="module-placeholder-card" aria-live="polite">
        <span className="module-placeholder-code">
          <Settings2 size={22} />
        </span>
        <h2>{title}</h2>
        <p>El listado, los formularios y los permisos de esta tabla se implementan en el siguiente bloque.</p>
      </div>
    </section>
  );
}
