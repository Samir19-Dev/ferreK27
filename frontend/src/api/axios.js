import axios from 'axios';

const TOKEN_KEY = 'ferrek27_token';
const USER_KEY = 'ferrek27_user';
const BASE_URL = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: BASE_URL,
  timeout: 30000,
  withCredentials: true,
});

let refreshPromise = null;

function limpiarSesion() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  if (!window.location.pathname.startsWith('/login')) {
    window.location.href = '/login';
  }
}

/**
 * Renueva el access token usando el refresh token HttpOnly. Las llamadas
 * concurrentes comparten la misma peticion para no rotar el token dos veces.
 */
export function renovarSesion() {
  if (!refreshPromise) {
    refreshPromise = axios
      .post(`${BASE_URL}/auth/refresh`, null, { withCredentials: true })
      .then(({ data }) => {
        localStorage.setItem(TOKEN_KEY, data.token);
        if (data.usuario) {
          localStorage.setItem(USER_KEY, JSON.stringify(data.usuario));
        }
        return data;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error?.response?.status;
    const original = error?.config || {};
    const url = original.url || '';
    const esLogin = url.includes('/auth/login');
    const esRefresh = url.includes('/auth/refresh');

    if (status === 401 && !esLogin && !esRefresh && !original._reintentado) {
      original._reintentado = true;
      try {
        const data = await renovarSesion();
        original.headers = original.headers || {};
        original.headers.Authorization = `Bearer ${data.token}`;
        return api(original);
      } catch {
        limpiarSesion();
        return Promise.reject(error);
      }
    }

    if (status === 401 && !esLogin) {
      limpiarSesion();
    }
    return Promise.reject(error);
  },
);

export function getErrorMessage(error) {
  const data = error?.response?.data;
  if (!data) {
    return error?.message === 'Network Error'
      ? 'No se pudo conectar con el servidor'
      : 'Ocurrio un error inesperado';
  }
  if (data.detalles && typeof data.detalles === 'object') {
    const primero = Object.values(data.detalles)[0];
    if (primero) return String(primero);
  }
  return data.mensaje || 'Ocurrio un error inesperado';
}

export async function descargarArchivo(url, nombre, tipo = 'application/octet-stream') {
  const response = await api.get(url, { responseType: 'blob' });
  const blob = new Blob([response.data], { type: tipo });
  const link = document.createElement('a');
  const objectUrl = URL.createObjectURL(blob);
  link.href = objectUrl;
  link.download = nombre;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(objectUrl);
}

export async function abrirPdf(url) {
  const response = await api.get(url, { responseType: 'blob' });
  const blob = new Blob([response.data], { type: 'application/pdf' });
  const objectUrl = URL.createObjectURL(blob);
  window.open(objectUrl, '_blank');
  setTimeout(() => URL.revokeObjectURL(objectUrl), 60000);
}

export default api;
