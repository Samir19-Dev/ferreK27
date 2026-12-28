import api from '../api/axios';

export const inventarioService = {
  movimientos: (productoId) =>
    api.get('/inventario/movimientos', { params: productoId ? { productoId } : {} }).then((r) => r.data),
  ajustar: (data) => api.post('/inventario/ajuste', data).then((r) => r.data),
  kardex: (productoId) => api.get(`/inventario/kardex/${productoId}`).then((r) => r.data),
};

export const compraService = {
  listar: (params = {}) => api.get('/compras', { params }).then((r) => r.data),
  registrar: (data) => api.post('/compras', data).then((r) => r.data),
};
