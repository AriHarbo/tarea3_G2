import { useState } from 'react';
import type { ReactNode } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  ChevronLeft,
  ChevronRight,
  Home,
  LogOut,
  Menu as MenuIcon,
  Lock,
} from 'lucide-react';
import { GrupoSantorunLogo } from '../BrandLogos';

export interface NavItem {
  to: string;
  label: string;
  icon: ReactNode;
  disabled?: boolean;
}

interface AppShellProps {
  appName: string;
  displayName: string;
  username: string;
  companyName: string;
  navItems: NavItem[];
  children: ReactNode;
}

/**
 * Visual shell reused from Tarea 2: collapsible sidebar, topbar, content area and footer.
 * Navigation is driven by the permissions returned by {@code /api/v1/session}.
 */
export function AppShell({ appName, displayName, username, companyName, navItems, children }: AppShellProps) {
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <div className="app-shell">
      <div
        className={`sidebar-backdrop ${mobileOpen ? 'is-visible' : ''}`}
        onClick={() => setMobileOpen(false)}
      />

      <aside
        className={`sidebar ${collapsed ? 'is-collapsed' : ''} ${mobileOpen ? 'is-mobile-open' : ''}`}
        aria-label="Menú lateral"
      >
        <div className="sidebar-header">
          {!collapsed && <span className="sidebar-logo">{appName}</span>}
          <button
            type="button"
            className="sidebar-collapse-btn"
            onClick={() => setCollapsed((prev) => !prev)}
            title={collapsed ? 'Expandir menú' : 'Contraer menú'}
            aria-label={collapsed ? 'Expandir menú' : 'Contraer menú'}
          >
            {collapsed ? <ChevronRight size={16} /> : <ChevronLeft size={16} />}
          </button>
        </div>

        <nav className="sidebar-nav">
          <NavLink
            to="/"
            end
            className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            title="Inicio"
          >
            <span className="sidebar-item-left">
              <Home size={16} />
              {!collapsed && <span className="sidebar-item-label">Inicio</span>}
            </span>
          </NavLink>

          <div className="sidebar-divider" />


          {navItems.map((item) =>
                  item.disabled ? (
                      <button
                          key={item.to}
                          type="button"
                          className="sidebar-item is-disabled"
                          disabled
                          aria-label={`${item.label}: sin permiso de lectura`}
                          title={`${item.label}: sin permiso de lectura`}
                      >
      <span className="sidebar-item-left">
        {item.icon}

        {!collapsed && (
            <span className="sidebar-item-label">
            {item.label}
          </span>
        )}
      </span>

                        {!collapsed && <Lock size={13} />}
                      </button>
                  ) : (
                      <NavLink
                          key={item.to}
                          to={item.to}
                          className={({ isActive }) =>
                              `sidebar-item ${isActive ? 'is-active' : ''}`
                          }
                          title={item.label}
                          onClick={() => setMobileOpen(false)}
                      >
      <span className="sidebar-item-left">
        {item.icon}

        {!collapsed && (
            <span className="sidebar-item-label">
            {item.label}
          </span>
        )}
      </span>
                      </NavLink>
                  )
          )}

        </nav>

        {!collapsed && (
          <div className="sidebar-footer">
            <strong>{companyName}</strong>
            <span>ASC WEB · © 2026 Grupo Santorun</span>
          </div>
        )}
      </aside>

      <div className="app-main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setMobileOpen(true)}
              aria-label="Abrir menú"
            >
              <MenuIcon size={18} />
            </button>
          </div>

          <div className="topbar-right">
            <div className="user-chip">
              <span className="user-chip-name">{displayName}</span>
              <span className="user-chip-username">{username}</span>
            </div>

            <button
              type="button"
              className="btn-ghost"
              onClick={() => navigate('/')}
              title="Volver al inicio"
              aria-label="Volver al inicio"
            >
              <LogOut size={15} />
            </button>
          </div>
        </header>

        <main className="app-content">
          <div>{children}</div>

          <footer className="app-footer">
            <GrupoSantorunLogo compact />
            <div>
              <div>ASC WEB · versión 1.0</div>
              <div>Desarrollado por RISOFLIN S.A., empresa de Grupo Santorun</div>
              <div>© 2026 Grupo Santorun. Todos los derechos reservados.</div>
            </div>
          </footer>
        </main>
      </div>
    </div>
  );
}
