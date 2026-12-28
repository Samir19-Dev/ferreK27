import { useCallback, useEffect, useRef, useState } from 'react';
import { Download, FileSpreadsheet, FileText, BarChart3, Filter, RefreshCw } from 'lucide-react';
import { PageHeader, Loading, Alert, EmptyState, StatCard } from '../../components/ui';
import { reporteService } from '../../services/reporteService';
import { money, number, date, monthLong, daysAgoInput, todayInput, timeOnly } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const REFRESCO_MS = 20000;

const tabs = [
  { key: 'resumen', label: 'Resumen' },
  { key: 'ventas-por-dia', label: 'Ventas por dia' },
  { key: 'ventas-por-mes', label: 'Ventas por mes' },
  { key: 'productos-mas-vendidos', label: 'Mas vendidos' },
  { key: 'inventario', label: 'Inventario' },
  { key: 'stock-bajo', label: 'Stock bajo' },
  { key: 'ventas-por-empleado', label: 'Por empleado' },
  { key: 'ganancias', label: 'Ganancias' },
  { key: 'compras-por-proveedor', label: 'Compras' },
];

const columnas = {
  'ventas-por-dia': [
    { key: 'fecha', label: 'Fecha', render: (v) => date(v) },
    { key: 'cantidad', label: 'Ventas', render: (v) => number(v) },
    { key: 'total', label: 'Total', render: (v) => money(v) },
  ],
  'ventas-por-mes': [
    { key: 'periodo', label: 'Periodo', render: (v) => monthLong(v) },
    { key: 'cantidad', label: 'Ventas', render: (v) => number(v) },
    { key: 'total', label: 'Total', render: (v) => money(v) },
  ],
  'productos-mas-vendidos': [
    { key: 'codigo', label: 'Codigo' },
    { key: 'nombre', label: 'Producto' },
    { key: 'cantidad', label: 'Cantidad', render: (v) => number(v) },
    { key: 'total', label: 'Total', render: (v) => money(v) },
  ],
  inventario: [
    { key: 'codigo', label: 'Codigo' },
    { key: 'nombre', label: 'Producto' },
    { key: 'categoria', label: 'Categoria' },
    { key: 'marca', label: 'Marca' },
    { key: 'stock', label: 'Stock' },
    { key: 'stockMinimo', label: 'Minimo' },
    { key: 'precioCompra', label: 'P. compra', render: (v) => money(v) },
    { key: 'precioVenta', label: 'P. venta', render: (v) => money(v) },
    { key: 'valorInventario', label: 'Valor', render: (v) => money(v) },
    { key: 'estado', label: 'Estado' },
  ],
  'stock-bajo': [
    { key: 'codigo', label: 'Codigo' },
    { key: 'nombre', label: 'Producto' },
    { key: 'stock', label: 'Stock' },
    { key: 'stockMinimo', label: 'Minimo' },
    { key: 'precioVenta', label: 'P. venta', render: (v) => money(v) },
  ],
  'ventas-por-empleado': [
    { key: 'empleado', label: 'Empleado' },
    { key: 'cantidad', label: 'Ventas', render: (v) => number(v) },
    { key: 'total', label: 'Total', render: (v) => money(v) },
  ],
  'compras-por-proveedor': [
    { key: 'proveedor', label: 'Proveedor' },
    { key: 'compras', label: 'Compras', render: (v) => number(v) },
    { key: 'total', label: 'Total', render: (v) => money(v) },
  ],
};

export default function Reportes() {
  const [tab, setTab] = useState('resumen');
  const [desde, setDesde] = useState(daysAgoInput(30));
  const [hasta, setHasta] = useState(todayInput());
  const [data, setData] = useState(null);
  const [resumen, setResumen] = useState(null);
  const [ganancias, setGanancias] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [exportando, setExportando] = useState('');
  const [ultima, setUltima] = useState(null);
  const [refrescando, setRefrescando] = useState(false);
  const solicitud = useRef(0);

  const usaRango = tab !== 'ventas-por-mes';

  const cargar = useCallback(
    async ({ silencioso = false } = {}) => {
      const id = ++solicitud.current;
      if (silencioso) setRefrescando(true);
      else setLoading(true);
      setError('');
      try {
        let nuevoData = null;
        let nuevoResumen = null;
        let nuevoGanancias = null;

        if (tab === 'resumen') {
          const [r, g] = await Promise.all([
            reporteService.resumen(desde, hasta),
            reporteService.ganancias(desde, hasta),
          ]);
          nuevoResumen = r;
          nuevoGanancias = g;
        } else if (tab === 'ganancias') {
          nuevoGanancias = await reporteService.ganancias(desde, hasta);
        } else if (tab === 'ventas-por-mes') {
          // El reporte mensual siempre cubre los ultimos 12 meses.
          nuevoData = await reporteService.ventasPorMes();
        } else {
          const loaders = {
            'ventas-por-dia': () => reporteService.ventasPorDia(desde, hasta),
            'productos-mas-vendidos': () => reporteService.productosMasVendidos(),
            inventario: () => reporteService.inventario(),
            'stock-bajo': () => reporteService.stockBajo(),
            'ventas-por-empleado': () => reporteService.ventasPorEmpleado(desde, hasta),
            'compras-por-proveedor': () => reporteService.comprasPorProveedor(),
          };
          nuevoData = await loaders[tab]();
        }

        if (id !== solicitud.current) return;
        setData(nuevoData);
        setResumen(nuevoResumen);
        setGanancias(nuevoGanancias);
        setUltima(new Date());
      } catch (err) {
        if (id === solicitud.current) setError(getErrorMessage(err));
      } finally {
        if (id === solicitud.current) {
          setLoading(false);
          setRefrescando(false);
        }
      }
    },
    [tab, desde, hasta],
  );

  useEffect(() => {
    cargar();
  }, [cargar]);

  // Refresco automatico: cada 20 s y al volver a la pestana.
  useEffect(() => {
    const intervalo = setInterval(() => {
      if (document.visibilityState === 'visible') cargar({ silencioso: true });
    }, REFRESCO_MS);
    const alEnfocar = () => cargar({ silencioso: true });
    const alCambiarVisibilidad = () => {
      if (document.visibilityState === 'visible') cargar({ silencioso: true });
    };
    window.addEventListener('focus', alEnfocar);
    document.addEventListener('visibilitychange', alCambiarVisibilidad);
    return () => {
      clearInterval(intervalo);
      window.removeEventListener('focus', alEnfocar);
      document.removeEventListener('visibilitychange', alCambiarVisibilidad);
    };
  }, [cargar]);

  const exportar = async (formato) => {
    setExportando(formato);
    try {
      if (tab === 'ventas-por-mes') {
        await reporteService.exportar('ventas-por-mes', formato);
      } else {
        const reporte = tab === 'resumen' ? 'ganancias' : tab;
        await reporteService.exportar(reporte, formato, desde, hasta);
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setExportando('');
    }
  };

  const columnasActuales = columnas[tab] || [];

  return (
    <div>
      <PageHeader
        title="Reportes"
        subtitle="Analisis de ventas, inventario, ganancias y compras. Se actualiza automaticamente."
        actions={
          <>
            <button
              className="btn-outline"
              onClick={() => cargar({ silencioso: true })}
              disabled={refrescando}
            >
              <RefreshCw size={16} className={refrescando ? 'animate-spin' : ''} /> Actualizar
            </button>
            <button className="btn-outline" onClick={() => exportar('csv')} disabled={Boolean(exportando)}>
              <Download size={16} /> CSV
            </button>
            <button className="btn-outline" onClick={() => exportar('xlsx')} disabled={Boolean(exportando)}>
              <FileSpreadsheet size={16} /> Excel
            </button>
            <button className="btn-dark" onClick={() => exportar('pdf')} disabled={Boolean(exportando)}>
              <FileText size={16} /> PDF
            </button>
          </>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      {usaRango && (
        <div className="card mb-4 p-4">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-end">
            <div>
              <label className="label">Desde</label>
              <input type="date" className="input" value={desde} onChange={(e) => setDesde(e.target.value)} />
            </div>
            <div>
              <label className="label">Hasta</label>
              <input type="date" className="input" value={hasta} onChange={(e) => setHasta(e.target.value)} />
            </div>
            <button className="btn-dark sm:ml-auto" onClick={() => cargar()}>
              <Filter size={16} /> Aplicar rango
            </button>
          </div>
        </div>
      )}

      <div className="mb-4 flex flex-wrap items-center gap-2">
        {tabs.map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={`rounded-full px-4 py-2 text-sm font-semibold transition ${
              tab === t.key ? 'bg-slate-900 text-white' : 'bg-white text-slate-600 hover:bg-slate-200'
            }`}
          >
            {t.label}
          </button>
        ))}
        <span className="ml-auto flex items-center gap-1.5 text-xs text-slate-400">
          <span className="inline-block h-2 w-2 rounded-full bg-emerald-500" />
          Actualizado {ultima ? timeOnly(ultima) : '...'}
        </span>
      </div>

      {!usaRango && (
        <p className="mb-4 text-xs text-slate-400">
          El reporte mensual muestra los ultimos 12 meses, incluyendo los meses sin ventas.
        </p>
      )}

      {loading ? (
        <Loading text="Generando reporte..." />
      ) : tab === 'resumen' ? (
        <div className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard title="Total ventas" value={money(resumen?.totalVentas)} hint={`${number(resumen?.cantidadVentas)} ventas`} />
            <StatCard title="Ganancia estimada" value={money(resumen?.gananciaEstimada)} tone="green" hint={`Margen ${ganancias?.margen ?? 0}%`} />
            <StatCard title="Ticket promedio" value={money(resumen?.ticketPromedio)} tone="blue" />
            <StatCard title="Total compras" value={money(resumen?.totalCompras)} tone="violet" />
          </div>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard title="Unidades vendidas" value={number(resumen?.unidadesVendidas)} />
            <StatCard title="Productos stock bajo" value={number(resumen?.productosStockBajo)} tone="red" />
            <StatCard title="Productos agotados" value={number(resumen?.productosAgotados)} tone="red" />
            <StatCard title="Ventas del periodo" value={number(resumen?.cantidadVentas)} tone="blue" />
          </div>
          <div className="card p-5 text-sm text-slate-500">
            Periodo analizado: <strong className="text-slate-700">{date(resumen?.desde)}</strong> al{' '}
            <strong className="text-slate-700">{date(resumen?.hasta)}</strong>
          </div>
        </div>
      ) : tab === 'ganancias' ? (
        <div className="grid gap-4 sm:grid-cols-3">
          <StatCard title="Total ventas" value={money(ganancias?.totalVentas)} />
          <StatCard title="Ganancia estimada" value={money(ganancias?.gananciaEstimada)} tone="green" />
          <StatCard title="Margen" value={`${ganancias?.margen ?? 0}%`} tone="blue" />
        </div>
      ) : !data || data.length === 0 ? (
        <EmptyState icon={BarChart3} text="No hay datos para este reporte" />
      ) : (
        <div className="card overflow-hidden">
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  {columnasActuales.map((c) => (
                    <th key={c.key} className="th">
                      {c.label}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {data.map((row, index) => (
                  <tr key={index} className="border-t border-slate-100 hover:bg-slate-50/60">
                    {columnasActuales.map((c) => (
                      <td key={c.key} className="td">
                        {c.render ? c.render(row[c.key]) : row[c.key] ?? '-'}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
