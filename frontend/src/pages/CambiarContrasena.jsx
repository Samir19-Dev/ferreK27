import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Wrench, Lock, ShieldCheck, Loader2, ArrowRight, LogOut } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getErrorMessage } from '../api/axios';

export default function CambiarContrasena() {
  const { user, initializing, cambiarContrasena, logout } = useAuth();
  const navigate = useNavigate();
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  if (initializing) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-950 text-sm text-slate-400">
        Cargando sesion...
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  const forzado = Boolean(user.debeCambiarContrasena);

  const onSubmit = async (event) => {
    event.preventDefault();
    setError('');
    if (nueva !== confirmacion) {
      setError('La confirmacion no coincide con la nueva contrasena');
      return;
    }
    setEnviando(true);
    try {
      await cambiarContrasena(actual, nueva);
      navigate(user.rol === 'ADMIN' ? '/admin' : '/pos', { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setEnviando(false);
    }
  };

  const salir = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-950 px-5 py-12">
      <div className="w-full max-w-md">
        <div className="mb-8 flex items-center gap-3">
          <div className="rounded-xl bg-brand-500 p-2.5 text-slate-900">
            <Wrench size={22} />
          </div>
          <div>
            <p className="text-lg font-bold text-white">FerreK27</p>
            <p className="text-[10px] uppercase tracking-widest text-slate-400">Inventario y POS</p>
          </div>
        </div>

        <div className="rounded-2xl bg-white p-6 shadow-xl">
          <div className="mb-4 flex items-center gap-2 text-brand-700">
            <ShieldCheck size={20} />
            <h1 className="text-lg font-bold text-slate-900">
              {forzado ? 'Cambia tu contrasena inicial' : 'Cambiar contrasena'}
            </h1>
          </div>

          <p className="text-sm text-slate-500">
            {forzado
              ? 'Por seguridad debes reemplazar la contrasena asignada antes de usar el sistema.'
              : 'Ingresa tu contrasena actual y define una nueva.'}
          </p>

          {forzado && (
            <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              El resto de la aplicacion permanece bloqueado hasta completar este paso.
            </div>
          )}

          <form onSubmit={onSubmit} className="mt-5 space-y-4">
            {error && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
                {error}
              </div>
            )}

            <div>
              <label className="label">Contrasena actual</label>
              <div className="relative">
                <Lock size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="password"
                  className="input pl-9"
                  value={actual}
                  onChange={(e) => setActual(e.target.value)}
                  autoComplete="current-password"
                  required
                />
              </div>
            </div>

            <div>
              <label className="label">Nueva contrasena</label>
              <div className="relative">
                <Lock size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="password"
                  className="input pl-9"
                  value={nueva}
                  onChange={(e) => setNueva(e.target.value)}
                  autoComplete="new-password"
                  minLength={10}
                  maxLength={72}
                  required
                />
              </div>
              <p className="mt-1 text-xs text-slate-400">
                Minimo 10 caracteres con mayuscula, minuscula, numero y simbolo.
              </p>
            </div>

            <div>
              <label className="label">Confirmar nueva contrasena</label>
              <div className="relative">
                <Lock size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="password"
                  className="input pl-9"
                  value={confirmacion}
                  onChange={(e) => setConfirmacion(e.target.value)}
                  autoComplete="new-password"
                  minLength={10}
                  maxLength={72}
                  required
                />
              </div>
            </div>

            <button type="submit" className="btn-dark w-full py-2.5" disabled={enviando}>
              {enviando ? <Loader2 className="animate-spin" size={18} /> : <ArrowRight size={18} />}
              {enviando ? 'Guardando...' : 'Cambiar contrasena'}
            </button>
          </form>

          <button
            type="button"
            onClick={salir}
            className="mt-4 flex w-full items-center justify-center gap-2 text-xs font-medium text-slate-500 hover:text-slate-700"
          >
            <LogOut size={14} />
            Cerrar sesion
          </button>
        </div>
      </div>
    </div>
  );
}
