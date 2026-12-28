import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

function CargandoSesion() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-950 text-sm text-slate-400">
      Cargando sesion...
    </div>
  );
}

export function ProtectedRoute({ role, children }) {
  const { user, initializing } = useAuth();
  const location = useLocation();

  if (initializing) {
    return <CargandoSesion />;
  }

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (user.debeCambiarContrasena) {
    return <Navigate to="/cambiar-contrasena" replace />;
  }

  if (role && user.rol !== role) {
    return <Navigate to={user.rol === 'ADMIN' ? '/admin' : '/pos'} replace />;
  }

  return children;
}

export function HomeRedirect() {
  const { user, initializing } = useAuth();
  if (initializing) return <CargandoSesion />;
  if (!user) return <Navigate to="/login" replace />;
  if (user.debeCambiarContrasena) return <Navigate to="/cambiar-contrasena" replace />;
  return <Navigate to={user.rol === 'ADMIN' ? '/admin' : '/pos'} replace />;
}
