import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Wrench, Lock, User, Loader2, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getErrorMessage } from '../api/axios';

export default function Login() {
  const { user, initializing, login } = useAuth();
  const navigate = useNavigate();
  const [identificador, setIdentificador] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  if (initializing) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-950 text-sm text-slate-400">
        Cargando sesion...
      </div>
    );
  }

  if (user) {
    return <Navigate to={user.debeCambiarContrasena ? '/cambiar-contrasena' : user.rol === 'ADMIN' ? '/admin' : '/pos'} replace />;
  }

  const onSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setEnviando(true);
    try {
      const usuario = await login(identificador.trim(), contrasena);
      navigate(usuario.debeCambiarContrasena ? '/cambiar-contrasena' : usuario.rol === 'ADMIN' ? '/admin' : '/pos', { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="flex min-h-screen bg-slate-950">
      <div className="relative hidden w-1/2 flex-col justify-between overflow-hidden bg-slate-900 p-12 lg:flex">
        <div className="absolute -right-24 -top-24 h-96 w-96 rounded-full bg-brand-500/20 blur-3xl" />
        <div className="absolute -bottom-32 -left-16 h-96 w-96 rounded-full bg-brand-600/10 blur-3xl" />
        <div className="relative flex items-center gap-3">
          <div className="rounded-xl bg-brand-500 p-3 text-slate-900">
            <Wrench size={26} />
          </div>
          <div>
            <p className="text-xl font-bold text-white">FerreK27</p>
            <p className="text-xs uppercase tracking-[0.2em] text-slate-400">Inventario y punto de venta</p>
          </div>
        </div>

        <div className="relative max-w-md">
          <h1 className="text-4xl font-extrabold leading-tight text-white">
            Todo el control de tu ferreteria en un solo lugar.
          </h1>
          <p className="mt-4 text-slate-400">
            Productos, inventario, compras, ventas, devoluciones y reportes con acceso por roles.
          </p>
          <div className="mt-8 grid grid-cols-3 gap-3 text-center">
            {[
              ['Inventario', 'Stock y kardex'],
              ['Ventas', 'POS rapido'],
              ['Reportes', 'PDF / Excel'],
            ].map(([titulo, detalle]) => (
              <div key={titulo} className="rounded-xl border border-white/10 bg-white/5 p-3">
                <p className="text-sm font-semibold text-white">{titulo}</p>
                <p className="mt-1 text-[11px] text-slate-400">{detalle}</p>
              </div>
            ))}
          </div>
        </div>

        <p className="relative text-xs text-slate-500">FerreK27 · Sistema de gestion para ferreterias</p>
      </div>

      <div className="flex w-full items-center justify-center bg-slate-100 px-5 py-12 lg:w-1/2">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <div className="rounded-xl bg-brand-500 p-2.5 text-slate-900">
              <Wrench size={22} />
            </div>
            <div>
              <p className="text-lg font-bold text-slate-900">FerreK27</p>
              <p className="text-[10px] uppercase tracking-widest text-slate-500">Inventario y POS</p>
            </div>
          </div>

          <h2 className="text-2xl font-bold text-slate-900">Iniciar sesion</h2>
          <p className="mt-1 text-sm text-slate-500">Ingresa con tu usuario o correo electronico.</p>

          <form onSubmit={onSubmit} className="mt-6 space-y-4">
            {error && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</div>
            )}

            <div>
              <label className="label">Usuario o correo</label>
              <div className="relative">
                <User size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  className="input pl-9"
                  value={identificador}
                  onChange={(e) => setIdentificador(e.target.value)}
                  placeholder="admin o admin@ferrek27.com"
                  autoComplete="username"
                  required
                />
              </div>
            </div>

            <div>
              <label className="label">Contrasena</label>
              <div className="relative">
                <Lock size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="password"
                  className="input pl-9"
                  value={contrasena}
                  onChange={(e) => setContrasena(e.target.value)}
                  placeholder="********"
                  autoComplete="current-password"
                  required
                />
              </div>
            </div>

            <button type="submit" className="btn-dark w-full py-2.5" disabled={enviando}>
              {enviando ? <Loader2 className="animate-spin" size={18} /> : <ArrowRight size={18} />}
              {enviando ? 'Ingresando...' : 'Ingresar'}
            </button>
          </form>

          <div className="mt-6 rounded-xl border border-dashed border-slate-300 bg-white p-4 text-xs text-slate-500">
            <p className="font-semibold text-slate-700">Usuario inicial</p>
            <p className="mt-1">
              Usuario: <span className="font-mono text-slate-800">admin</span> · Contrasena:{' '}
              <span className="font-mono text-slate-800">Admin123*</span>
            </p>
            <p className="mt-2 text-slate-400">
              En una instalacion nueva el sistema pedira cambiarla al entrar.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
