interface PlaceholderPageProps {
  title: string;
  description?: string;
}

/** Temporary screen for a resource whose table is not implemented yet: reserves the table area. */
export function PlaceholderPage({ title, description }: PlaceholderPageProps) {
  return (
    <section>
        <div>
          <h1>{title}</h1>
          {description && <p>{description}</p>}
        </div>
    </section>
  );
}
