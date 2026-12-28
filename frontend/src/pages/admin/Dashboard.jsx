import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import {
  DollarSign,
  Receipt,
  TrendingUp,
  PackageX,
  AlertTriangle,
  ArrowRight,
  RefreshCw,
} from 'lucide-react';
import { PageHeader, StatCard, Loading, Alert, EmptyState, Badge } from '../../components/ui';
import { reporteService } from '../../services/reporteService';
import { money, number, date, monthShort, timeOnly } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const REFRESCO_MS = 30000;

export default function Dashboard() {
  const [resumen, setResumen] = useState(null);
  const [porDia, setPorDia] = useState([]);
  const [porMes, setPorMes] = useState([]);
  const [topProductos, setTopProductos] = useState([]);
  const [stockBajo, setStockBajo] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [ultima, setUltima] = useState(null);
  const [refrescando, setRefrescando] = useState(false);
  const solicitud = useRef(0);

  const cargar = useCallback(async ({ silencioso = false } = {}) => {
    const id = ++solicitud.current;
    if (silencioso) setRefrescando(true);
    else setLoading(true);
    try {
      const [r, d, m, t, s] = await Promise.all([
        reporteService.resumen(),
        reporteService.ventasPorDia(),
        reporteService.ventasPorMes(),
        reporteService.productosMasVendidos(),
        reporteService.stockBajo(),
      ]);
      if (id !== solicitud.current) return;
      setResumen(r);
      setPorDia([...d].reverse().slice(-14));
      setPorMes(m);
      setTopProductos(t.slice(0, 6));
      setStockBajo(s.slice(0, 6));
      setError('');
      setUltima(new Date());
    } catch (err) {
      if (id === solicitud.current) setError(getErrorMessage(err));
    } finally {
      if (id === solicitud.current) {
        setLoading(false);
        setRefrescando(false);
      }
    }
  }, []);

  useEffect(() => {
    cargar();
  }, [cargar]);

  // Refresco automatico: cada 30 s y al volver a la pestana.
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

  if (loading) return <Loading text="Cargando dashboard..." />;
  if (error) return <Alert type="error">{error}</Alert>;

  const chartData = porDia.map((d) => ({
    fecha: String(d.fecha).slice(5),
    total: Number(d.total || 0),
  }));

  const mensualData = porMes.map((m) => ({
    periodo: monthShort(m.periodo),
    total: Number(m.total || 0),
    cantidad: Number(m.cantidad || 0),
  }));

  return (
    <div>
      <PageHeader
        title="Dashboard"
        subtitle={`Resumen de los ultimos 30 dias · ${date(resumen?.desde)} al ${date(resumen?.hasta)}`}
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-xs text-slate-400">
              Actualizado {ultima ? timeOnly(ultima) : '...'}
            </span>
            <button className="btn-outline" onClick={() => cargar({ silencioso: true })} disabled={refrescando}>
              <RefreshCw size={16} className={refrescando ? 'animate-spin' : ''} /> Actualizar
            </button>
            <Link to="/admin/reportes" className="btn-dark">
              Ver reportes <ArrowRight size={16} />
            </Link>
          </div>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard title="Ventas del periodo" value={money(resumen?.totalVentas)} icon={DollarSign} hint={`${number(resumen?.cantidadVentas)} ventas`} />
        <StatCard title="Ganancia estimada" value={money(resumen?.gananciaEstimada)} icon={TrendingUp} tone="green" hint={`Ticket promedio ${money(resumen?.ticketPromedio)}`} />
        <StatCard title="Unidades vendidas" value={number(resumen?.unidadesVendidas)} icon={Receipt} tone="blue" hint={`Compras ${money(resumen?.totalCompras)}`} />
        <StatCard title="Stock bajo" value={number(resumen?.productosStockBajo)} icon={AlertTriangle} tone="red" hint={`${number(resumen?.productosAgotados)} productos agotados`} />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-bold uppercase tracking-wide text-slate-500">Ventas por dia</h2>
            <Badge color="amber">{chartData.length} dias</Badge>
          </div>
          {chartData.length === 0 ? (
            <EmptyState text="Aun no hay ventas registradas" />
          ) : (
            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="fecha" tick={{ fontSize: 11 }} stroke="#94a3b8" />
                  <YAxis tick={{ fontSize: 11 }} stroke="#94a3b8" width={70} tickFormatter={(v) => number(v)} />
                  <Tooltip formatter={(value) => money(value)} labelStyle={{ fontSize: 12 }} />
                  <Bar dataKey="total" fill="#f59e0b" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-5">
          <h2 className="mb-4 text-sm font-bold uppercase tracking-wide text-slate-500">Productos mas vendidos</h2>
          {topProductos.length === 0 ? (
            <EmptyState text="Sin ventas todavia" />
          ) : (
            <ul className="space-y-3">
              {topProductos.map((p) => (
                <li key={p.productoId} className="flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-800">{p.nombre}</p>
                    <p className="text-xs text-slate-400">{p.codigo}</p>
                  </div>
                  <span className="shrink-0 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-600">
                    {number(p.cantidad)} u.
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="card mt-6 p-5">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-500">Ventas por mes</h2>
          <Badge color="blue">Ultimos {mensualData.length} meses</Badge>
        </div>
        {mensualData.length === 0 ? (
          <EmptyState text="Aun no hay ventas registradas" />
        ) : (
          <div className="h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={mensualData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                <XAxis dataKey="periodo" tick={{ fontSize: 11 }} stroke="#94a3b8" />
                <YAxis tick={{ fontSize: 11 }} stroke="#94a3b8" width={70} tickFormatter={(v) => number(v)} />
                <Tooltip
                  formatter={(value, name) => (name === 'total' ? money(value) : number(value))}
                  labelStyle={{ fontSize: 12 }}
                />
                <Bar dataKey="total" name="Total" fill="#0ea5e9" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      <div className="card mt-6 p-5">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-500">Alertas de inventario</h2>
          <Link to="/admin/productos" className="text-xs font-semibold text-brand-700 hover:underline">
            Ver productos
          </Link>
        </div>
        {stockBajo.length === 0 ? (
          <EmptyState icon={PackageX} text="Todos los productos tienen stock suficiente" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead>
                <tr className="border-b border-slate-200">
                  <th className="th">Codigo</th>
                  <th className="th">Producto</th>
                  <th className="th">Stock</th>
                  <th className="th">Minimo</th>
                  <th className="th">Precio venta</th>
                </tr>
              </thead>
              <tbody>
                {stockBajo.map((p) => (
                  <tr key={p.codigo} className="border-b border-slate-100 last:border-0">
                    <td className="td font-mono text-xs">{p.codigo}</td>
                    <td className="td font-medium">{p.nombre}</td>
                    <td className="td">
                      <Badge color={p.stock === 0 ? 'red' : 'amber'}>{p.stock}</Badge>
                    </td>
                    <td className="td">{p.stockMinimo}</td>
                    <td className="td">{money(p.precioVenta)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
