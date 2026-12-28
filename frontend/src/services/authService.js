import api from '../api/axios';

export const authService = {
  login: (identificador, contrasena) =>
    api.post('/auth/login', { identificador, contrasena }).then((r) => r.data),
  perfil: () => api.get('/auth/perfil').then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
};
