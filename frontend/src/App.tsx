
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Building2, FileText, Hash, MapPin, Monitor, Warehouse } from 'lucide-react';
import { AppShell } from './components/layout/AppShell';
import type { NavItem } from './components/layout/AppShell';
import { useSession } from './hooks/useSession';
import { HomePage } from './pages/HomePage';
import { RequirePermission } from './components/RequirePermission.tsx';
import { EstablishmentsPage } from './pages/EstablishmentsPage';
import { EmissionPointsPage } from './pages/EmissionPointsPage';
import { PosTerminalsPage } from './pages/PosTerminalsPage';
import { WarehousesPage } from './pages/WarehousesPage';
import { SriSequencesPage } from './pages/SriSequencesPage';
import { DocumentSequencesPage } from './pages/DocumentSequencesPage';

const NAV_ITEMS: (NavItem & { permission: string })[] = [
  {
    to: '/configuration/establishments',
    label: 'Establecimientos',
    icon: <Building2 size={16} />,
    permission: 'configuration.establishments.read',
  },
  {
    to: '/configuration/emission-points',
    label: 'Puntos de emisión',
    icon: <MapPin size={16} />,
    permission: 'configuration.emission_points.read',
  },
  {
    to: '/configuration/pos-terminals',
    label: 'Puntos de venta',
    icon: <Monitor size={16} />,
    permission: 'configuration.pos_terminals.read',
  },
  {
    to: '/configuration/sri-sequences',
    label: 'Secuencias SRI',
    icon: <Hash size={16} />,
    permission: 'configuration.sequences.read',
  },
  {
    to: '/configuration/document-sequences',
    label: 'Secuencias de documentos',
    icon: <FileText size={16} />,
    permission: 'configuration.sequences.read',
  },
  {
    to: '/configuration/warehouses',
    label: 'Almacenes',
    icon: <Warehouse size={16} />,
    permission: 'configuration.warehouses.read',
  },
];

export function App() {
  const { session, loading, isFallback, error } = useSession();

  if (loading) {
    return (
        <div className="loading-screen">
          <div className="spinner" />
        </div>
    );
  }

  if (error || !session) {
    return (
        <div className="loading-screen">
          <div>
            <h2>Sesión no disponible</h2>
            <p>{error || 'No se pudo autenticar la sesión.'}</p>

            <button onClick={() => window.location.reload()}>
              Reintentar
            </button>
          </div>
        </div>
    );
  }

  const navItems = NAV_ITEMS.map((item) => ({
    ...item,
    disabled: !session.modules.includes('configuration')
        || !session.permissions.includes(item.permission),
  }));


  return (
      <BrowserRouter>
        <AppShell
            appName="ASC WEB"
            displayName={session.username}
            username={session.username}
            companyName="Empresa de sesión"
            navItems={navItems}
        >
          <Routes>
            <Route
                path="/"
                element={
                  <HomePage
                      displayName={session.username}
                      companyName="Empresa de sesión"
                      isFallback={isFallback}
                  />
                }
            />



              <Route
                  path="/configuration/establishments"
                  element={
                      <RequirePermission
                          permissions={session.permissions}
                          required="configuration.establishments.read"
                      >
                          <EstablishmentsPage
                              permissions={session.permissions}
                          />
                      </RequirePermission>
                  }
              />



              <Route
                  path="/configuration/emission-points"
                  element={
                      <RequirePermission
                          permissions={session.permissions}
                          required="configuration.emission_points.read"
                      >
                          <EmissionPointsPage
                              permissions={session.permissions}
                          />
                      </RequirePermission>
                  }
              />



              <Route
                path="/configuration/pos-terminals"
                element={
                  <RequirePermission
                      permissions={session.permissions}
                      required="configuration.pos_terminals.read"
                  >
                      <PosTerminalsPage
                          permissions={session.permissions}
                      />
                  </RequirePermission>
                }
            />

            <Route
                path="/configuration/sri-sequences"
                element={
                    <RequirePermission
                        permissions={session.permissions}
                        required="configuration.sequences.read"
                    >
                        <SriSequencesPage
                            permissions={session.permissions}
                        />
                    </RequirePermission>
                }
            />

            <Route
                path="/configuration/document-sequences"
                element={
                    <RequirePermission
                        permissions={session.permissions}
                        required="configuration.sequences.read"
                    >
                        <DocumentSequencesPage
                            permissions={session.permissions}
                        />
                    </RequirePermission>
                }
            />

            <Route
                path="/configuration/warehouses"
                element={
                  <RequirePermission
                      permissions={session.permissions}
                      required="configuration.warehouses.read"
                  >
                      <WarehousesPage
                          permissions={session.permissions}
                      />
                  </RequirePermission>
                }
            />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AppShell>
      </BrowserRouter>
  );
}
