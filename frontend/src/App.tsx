import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Building2, FileText, Hash, MapPin, Monitor, Warehouse } from 'lucide-react';
import { AppShell } from './components/layout/AppShell';
import type { NavItem } from './components/layout/AppShell';
import { useSession } from './hooks/useSession';
import { HomePage } from './pages/HomePage';
import { PlaceholderPage } from './pages/PlaceholderPage';

const NAV_ITEMS: NavItem[] = [
  { to: '/configuration/establishments', label: 'Establecimientos', icon: <Building2 size={16} /> },
  { to: '/configuration/emission-points', label: 'Puntos de emisión', icon: <MapPin size={16} /> },
  { to: '/configuration/pos-terminals', label: 'Puntos de venta', icon: <Monitor size={16} /> },
  { to: '/configuration/sri-sequences', label: 'Secuencias SRI', icon: <Hash size={16} /> },
  { to: '/configuration/document-sequences', label: 'Secuencias de documentos', icon: <FileText size={16} /> },
  { to: '/configuration/warehouses', label: 'Almacenes', icon: <Warehouse size={16} /> },
];

export function App() {
  const { session, loading, isFallback } = useSession();

  if (loading) {
    return (
      <div className="loading-screen">
        <div className="spinner" />
      </div>
    );
  }

  return (
    <BrowserRouter>
      <AppShell
        appName="ASC WEB"
        displayName={session.user.displayName}
        username={session.user.username}
        companyName={session.company.name}
        navItems={NAV_ITEMS}
      >
        <Routes>
          <Route
            path="/"
            element={
              <HomePage
                displayName={session.user.displayName}
                companyName={session.company.name}
                isFallback={isFallback}
              />
            }
          />
          <Route
            path="/configuration/establishments"
            element={<PlaceholderPage title="Establecimientos" description="Establecimientos de la empresa." />}
          />
          <Route
            path="/configuration/emission-points"
            element={<PlaceholderPage title="Puntos de emisión" description="Puntos de emisión por establecimiento." />}
          />
          <Route
            path="/configuration/pos-terminals"
            element={<PlaceholderPage title="Puntos de venta" description="Terminales POS por empresa." />}
          />
          <Route
            path="/configuration/sri-sequences"
            element={<PlaceholderPage title="Secuencias SRI" description="Secuencias de comprobantes electrónicos." />}
          />
          <Route
            path="/configuration/document-sequences"
            element={<PlaceholderPage title="Secuencias de documentos" description="Secuencias por tipo de documento y período." />}
          />
          <Route
            path="/configuration/warehouses"
            element={<PlaceholderPage title="Almacenes" description="Almacenes por empresa y establecimiento." />}
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AppShell>
    </BrowserRouter>
  );
}
