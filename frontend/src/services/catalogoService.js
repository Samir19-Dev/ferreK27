import api from '../api/axios';

export const productoService = {
  listar: (params = {}) => api.get('/productos', { params }).then((r) => r.data),
  buscar: (texto) => api.get('/productos/buscar', { params: { texto } }).then((r) => r.data),
  obtener: (id) => api.get(`/productos/${id}`).then((r) => r.data),
  crear: (data) => api.post('/productos', data).then((r) => r.data),
  actualizar: (id, data) => api.put(`/productos/${id}`, data).then((r) => r.data),
  cambiarEstado: (id, estado) =>
    api.patch(`/productos/${id}/estado`, null, { params: { estado } }).then((r) => r.data),
  eliminar: (id) => api.delete(`/productos/${id}`).then((r) => r.data),
  stockBajo: () => api.get('/productos/stock-bajo').then((r) => r.data),
  agotados: () => api.get('/productos/agotados').then((r) => r.data),
};

export const categoriaService = {
  listar: (soloActivas) =>
    api.get('/categorias', { params: soloActivas ? { soloActivas: true } : {} }).then((r) => r.data),
  crear: (data) => api.post('/categorias', data).then((r) => r.data),
  actualizar: (id, data) => api.put(`/categorias/${id}`, data).then((r) => r.data),
  cambiarEstado: (id, estado) =>
    api.patch(`/categorias/${id}/estado`, null, { params: { estado } }).then((r) => r.data),
  eliminar: (id) => api.delete(`/categorias/${id}`).then((r) => r.data),
};

export const proveedorService = {
  listar: (soloActivos) =>
    api.get('/proveedores', { params: soloActivos ? { soloActivos: true } : {} }).then((r) => r.data),
  crear: (data) => api.post('/proveedores', data).then((r) => r.data),
  actualizar: (id, data) => api.put(`/proveedores/${id}`, data).then((r) => r.data),
  cambiarEstado: (id, estado) =>
    api.patch(`/proveedores/${id}/estado`, null, { params: { estado } }).then((r) => r.data),
  eliminar: (id) => api.delete(`/proveedores/${id}`).then((r) => r.data),
};
