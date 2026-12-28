import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Package,
  Tags,
  Truck,
  ShoppingCart,
  Boxes,
  History,
  Users,
  Receipt,
  RotateCcw,
  BarChart3,
  Settings,
  LogOut,
  KeyRound,
  Menu,
  X,
  Wrench,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const adminNav = [
  { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/admin/productos', label: 'Productos', icon: Package },
  { to: '/admin/categorias', label: 'Categorias', icon: Tags },
  { to: '/admin/proveedores', label: 'Proveedores', icon: Truck },
  { to: '/admin/compras', label: 'Compras', icon: ShoppingCart },
  { to: '/admin/inventario', label: 'Inventario', icon: Boxes },
  { to: '/admin/kardex', label: 'Kardex', icon: History },
  { to: '/admin/empleados', label: 'Empleados', icon: Users },
  { to: '/admin/ventas', label: 'Ventas', icon: Receipt },
  { to: '/admin/devoluciones', label: 'Devoluciones', icon: RotateCcw },
  { to: '/admin/reportes', label: 'Reportes', icon: BarChart3 },
  { to: '/admin/configuracion', label: 'Configuracion', icon: Settings },
];

const empleadoNav = [
  { to: '/pos', label: 'Punto de venta', icon: ShoppingCart },
  { to: '/stock', label: 'Consulta de stock', icon: Boxes },
  { to: '/mis-ventas', label: 'Mis ventas', icon: Receipt },
];

export default function Layout() {
  const { user, logout, isAdmin } = useAuth();
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();
  const nav = isAdmin ? adminNav : empleadoNav;

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="min-h-screen bg-slate-100">
      {open && (
        <button
          type="button"
          aria-label="Cerrar menu"
          className="fixed inset-0 z-30 bg-slate-900/40 lg:hidden"
          onClick={() => setOpen(false)}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-64 transform flex-col bg-slate-900 text-slate-300 transition-transform duration-200 lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center justify-between border-b border-white/10 px-5">
          <div className="flex items-center gap-2">
            <div className="rounded-lg bg-brand-500 p-2 text-slate-900">
              <Wrench size={18} />
            </div>
            <div>
              <p className="text-sm font-bold tracking-wide text-white">FerreK27</p>
              <p className="text-[10px] uppercase tracking-widest text-slate-400">Inventario y POS</p>
            </div>
          </div>
          <button type="button" className="text-slate-400 lg:hidden" onClick={() => setOpen(false)}>
            <X size={18} />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
          {nav.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                    isActive
                      ? 'bg-brand-500 text-slate-900 shadow'
                      : 'text-slate-300 hover:bg-white/10 hover:text-white'
                  }`
                }
              >
                <Icon size={18} />
                {item.label}
              </NavLink>
            );
          })}
        </nav>

        <div className="border-t border-white/10 p-3">
          <button
            type="button"
            onClick={() => navigate('/cambiar-contrasena')}
            className="mb-1 flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-slate-300 transition hover:bg-white/10 hover:text-white"
          >
            <KeyRound size={18} />
            Cambiar contrasena
          </button>
          <button
            type="button"
            onClick={handleLogout}
            className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-slate-300 transition hover:bg-rose-500/20 hover:text-rose-200"
          >
            <LogOut size={18} />
            Cerrar sesion
          </button>
        </div>
      </aside>

      <div className="lg:pl-64">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              onClick={() => setOpen(true)}
            >
              <Menu size={20} />
            </button>
            <div>
              <p className="text-sm font-semibold text-slate-800">{user?.nombre}</p>
              <p className="text-xs text-slate-500">
                {isAdmin ? 'Administrador' : 'Empleado'} · {user?.usuario}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {!isAdmin && (
              <span className="hidden rounded-full bg-brand-100 px-3 py-1 text-xs font-semibold text-brand-800 sm:inline">
                Modo venta
              </span>
            )}
            <button type="button" onClick={handleLogout} className="btn-outline btn-sm">
              <LogOut size={14} />
              Salir
            </button>
          </div>
        </header>

        <main className="p-4 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
