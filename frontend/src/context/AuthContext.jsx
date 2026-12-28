import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import api, { renovarSesion } from '../api/axios';

const AuthContext = createContext(null);

const TOKEN_KEY = 'ferrek27_token';
const USER_KEY = 'ferrek27_user';

function leerUsuario() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(leerUsuario);
  const [loading, setLoading] = useState(false);
  const [initializing, setInitializing] = useState(() => Boolean(leerUsuario()));

  // Al recargar la pagina se renueva el access token corto con la cookie
  // HttpOnly. Si la cookie ya no es valida, la sesion se descarta.
  useEffect(() => {
    if (!leerUsuario()) {
      setInitializing(false);
      return undefined;
    }
    let activo = true;
    renovarSesion()
      .then((data) => {
        if (!activo) return;
        localStorage.setItem(TOKEN_KEY, data.token);
        localStorage.setItem(USER_KEY, JSON.stringify(data.usuario));
        setUser(data.usuario);
      })
      .catch(() => {
        if (!activo) return;
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        setUser(null);
      })
      .finally(() => {
        if (activo) setInitializing(false);
      });
    return () => {
      activo = false;
    };
  }, []);

  const login = useCallback(async (identificador, contrasena) => {
    setLoading(true);
    try {
      const { data } = await api.post('/auth/login', { identificador, contrasena });
      localStorage.setItem(TOKEN_KEY, data.token);
      localStorage.setItem(USER_KEY, JSON.stringify(data.usuario));
      setUser(data.usuario);
      return data.usuario;
    } finally {
      setLoading(false);
    }
  }, []);

  const logout = useCallback(async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // La sesion es stateless; se ignora cualquier error al cerrar.
    }
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  const cambiarContrasena = useCallback(async (contrasenaActual, contrasenaNueva) => {
    const { data } = await api.post('/auth/cambiar-contrasena', {
      contrasenaActual,
      contrasenaNueva,
    });
    localStorage.setItem(TOKEN_KEY, data.token);
    localStorage.setItem(USER_KEY, JSON.stringify(data.usuario));
    setUser(data.usuario);
    return data.usuario;
  }, []);

  const value = useMemo(
    () => ({
      user,
      loading,
      initializing,
      login,
      logout,
      cambiarContrasena,
      isAuthenticated: Boolean(user),
      isAdmin: user?.rol === 'ADMIN',
      isEmpleado: user?.rol === 'EMPLEADO',
      debeCambiarContrasena: Boolean(user?.debeCambiarContrasena),
    }),
    [user, loading, initializing, login, logout, cambiarContrasena],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth debe usarse dentro de AuthProvider');
  }
  return context;
}
