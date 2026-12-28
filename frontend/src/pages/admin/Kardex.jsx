import { useEffect, useMemo, useState } from 'react';
import { History, ArrowDownCircle, ArrowUpCircle, Boxes } from 'lucide-react';
import { PageHeader, Badge, Loading, Alert, EmptyState, StatCard } from '../../components/ui';
import { inventarioService } from '../../services/inventarioService';
import { productoService } from '../../services/catalogoService';
import { dateTime, number } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const tipoColor = { ENTRADA: 'green', SALIDA: 'red', AJUSTE: 'amber', DEVOLUCION: 'blue' };

export default function Kardex() {
  const [productos, setProductos] = useState([]);
  const [productoId, setProductoId] = useState('');
  const [movimientos, setMovimientos] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    productoService
      .listar()
      .then((data) => {
        setProductos(data);
        if (data.length > 0) setProductoId(String(data[0].id));
      })
      .catch((err) => setError(getErrorMessage(err)));
  }, []);

  useEffect(() => {
    if (!productoId) return;
    setLoading(true);
    setError('');
    inventarioService
      .kardex(productoId)
      .then(setMovimientos)
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [productoId]);

  const producto = productos.find((p) => String(p.id) === String(productoId));

  const resumen = useMemo(() => {
    const entradas = movimientos.filter((m) => m.cantidadMovimiento > 0).reduce((a, m) => a + m.cantidadMovimiento, 0);
    const salidas = movimientos.filter((m) => m.cantidadMovimiento < 0).reduce((a, m) => a + Math.abs(m.cantidadMovimiento), 0);
    return { entradas, salidas };
  }, [movimientos]);

  return (
    <div>
      <PageHeader title="Kardex" subtitle="Historial completo de movimientos por producto." />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <div className="max-w-md">
          <label className="label">Producto</label>
          <select className="input" value={productoId} onChange={(e) => setProductoId(e.target.value)}>
            <option value="">Seleccione un producto</option>
            {productos.map((p) => (
              <option key={p.id} value={p.id}>
                {p.codigo} - {p.nombre}
              </option>
            ))}
          </select>
        </div>
      </div>

      {producto && (
        <div className="mb-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard title="Stock actual" value={number(producto.stock)} icon={Boxes} hint={`Minimo ${producto.stockMinimo}`} />
          <StatCard title="Total entradas" value={number(resumen.entradas)} icon={ArrowUpCircle} tone="green" hint="Unidades ingresadas" />
          <StatCard title="Total salidas" value={number(resumen.salidas)} icon={ArrowDownCircle} tone="red" hint="Unidades vendidas/ajustadas" />
          <StatCard title="Movimientos" value={number(movimientos.length)} icon={History} tone="blue" hint="Registros historicos" />
        </div>
      )}

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : movimientos.length === 0 ? (
          <EmptyState icon={History} text="Seleccione un producto con movimientos para ver su kardex" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">#</th>
                  <th className="th">Fecha</th>
                  <th className="th">Tipo</th>
                  <th className="th">Anterior</th>
                  <th className="th">Movimiento</th>
                  <th className="th">Final</th>
                  <th className="th">Motivo</th>
                  <th className="th">Usuario</th>
                </tr>
              </thead>
              <tbody>
                {movimientos.map((m, index) => (
                  <tr key={m.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td text-xs text-slate-400">{index + 1}</td>
                    <td className="td whitespace-nowrap text-xs">{dateTime(m.fechaMovimiento)}</td>
                    <td className="td">
                      <Badge color={tipoColor[m.tipoMovimiento] || 'slate'}>{m.tipoMovimiento}</Badge>
                    </td>
                    <td className="td">{m.cantidadAnterior}</td>
                    <td className={`td font-semibold ${m.cantidadMovimiento >= 0 ? 'text-emerald-600' : 'text-rose-600'}`}>
                      {m.cantidadMovimiento > 0 ? `+${m.cantidadMovimiento}` : m.cantidadMovimiento}
                    </td>
                    <td className="td font-semibold">{m.cantidadFinal}</td>
                    <td className="td text-slate-500">{m.motivo || '-'}</td>
                    <td className="td text-slate-500">{m.usuario}</td>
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
