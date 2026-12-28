import api, { descargarArchivo } from '../api/axios';
import { endOfDayIso, startOfDayIso } from '../utils/format';

const rango = (desde, hasta) => {
  const params = {};
  if (desde) params.desde = startOfDayIso(desde);
  if (hasta) params.hasta = endOfDayIso(hasta);
  return params;
};

export const reporteService = {
  resumen: (desde, hasta) => api.get('/reportes/resumen', { params: rango(desde, hasta) }).then((r) => r.data),
  ventasPorDia: (desde, hasta) =>
    api.get('/reportes/ventas-por-dia', { params: rango(desde, hasta) }).then((r) => r.data),
  ventasPorMes: (desde, hasta) =>
    api.get('/reportes/ventas-por-mes', { params: rango(desde, hasta) }).then((r) => r.data),
  productosMasVendidos: () => api.get('/reportes/productos-mas-vendidos').then((r) => r.data),
  inventario: () => api.get('/reportes/inventario').then((r) => r.data),
  stockBajo: () => api.get('/reportes/stock-bajo').then((r) => r.data),
  ventasPorEmpleado: (desde, hasta) =>
    api.get('/reportes/ventas-por-empleado', { params: rango(desde, hasta) }).then((r) => r.data),
  ganancias: (desde, hasta) =>
    api.get('/reportes/ganancias', { params: rango(desde, hasta) }).then((r) => r.data),
  comprasPorProveedor: () => api.get('/reportes/compras-por-proveedor').then((r) => r.data),
  exportar: (reporte, formato, desde, hasta) => {
    const params = new URLSearchParams({ reporte, formato, ...rango(desde, hasta) });
    const ext = formato === 'excel' ? 'xlsx' : formato;
    return descargarArchivo(`/reportes/export?${params.toString()}`, `reporte-${reporte}.${ext}`);
  },
};
