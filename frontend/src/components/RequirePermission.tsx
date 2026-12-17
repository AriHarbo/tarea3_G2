
import type { ReactNode } from 'react';

interface RequirePermissionProps {
    permissions: string[];
    required: string;
    children: ReactNode;
}

/** Prevents navigation to unauthorized resources. */
export function RequirePermission({
                                      permissions,
                                      required,
                                      children,
                                  }: RequirePermissionProps) {
    if (!permissions.includes(required)) {
        return (
            <section role="alert">
                <h2>Acceso restringido</h2>
                <p>
                    No tenés permisos para acceder a esta opción.
                </p>
            </section>
        );
    }

    return <>{children}</>;
}
