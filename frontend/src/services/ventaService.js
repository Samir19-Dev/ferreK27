import api from '../api/axios';

export const ventaService = {
  listar: (params = {}) => api.get('/ventas', { params }).then((r) => r.data),
  obtener: (id) => api.get(`/ventas/${id}`).then((r) => r.data),
  registrar: (data) => api.post('/ventas', data).then((r) => r.data),
  anular: (id, motivo) => api.post(`/ventas/${id}/anular`, { motivo }).then((r) => r.data),
  comprobanteUrl: (id) => `/ventas/${id}/comprobante`,
};

export const devolucionService = {
  listar: () => api.get('/devoluciones').then((r) => r.data),
  registrar: (data) => api.post('/devoluciones', data).then((r) => r.data),
};
