import api from '../api/axios';

export const usuarioService = {
  listar: (rol) => api.get('/usuarios', { params: rol ? { rol } : {} }).then((r) => r.data),
  obtener: (id) => api.get(`/usuarios/${id}`).then((r) => r.data),
  crear: (data) => api.post('/usuarios', data).then((r) => r.data),
  actualizar: (id, data) => api.put(`/usuarios/${id}`, data).then((r) => r.data),
  cambiarEstado: (id, estado) =>
    api.patch(`/usuarios/${id}/estado`, null, { params: { estado } }).then((r) => r.data),
  eliminar: (id) => api.delete(`/usuarios/${id}`).then((r) => r.data),
};

export const configuracionService = {
  obtener: () => api.get('/configuracion').then((r) => r.data),
  actualizar: (data) => api.put('/configuracion', data).then((r) => r.data),
};
