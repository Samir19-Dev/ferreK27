import { useEffect, useMemo, useState } from 'react';
import { Plus, RotateCcw, FileText } from 'lucide-react';
import { PageHeader, Modal, Field, Loading, Alert, EmptyState, Badge } from '../../components/ui';
import { devolucionService, ventaService } from '../../services/ventaService';
import { money, dateTime } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

export default function Devoluciones() {
  const [devoluciones, setDevoluciones] = useState([]);
  const [ventas, setVentas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [ventaId, setVentaId] = useState('');
  const [motivo, setMotivo] = useState('');
  const [cantidades, setCantidades] = useState({});
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      setDevoluciones(await devolucionService.listar());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargar();
    ventaService
      .listar()
      .then((data) => setVentas(data.filter((v) => v.estado === 'COMPLETADA')))
      .catch(() => {});
  }, []);

  const venta = useMemo(() => ventas.find((v) => String(v.id) === String(ventaId)), [ventas, ventaId]);

  const abrirModal = () => {
    setVentaId('');
    setMotivo('');
    setCantidades({});
    setFormError('');
    setModalOpen(true);
  };

  const seleccionarVenta = (value) => {
    setVentaId(value);
    setCantidades({});
  };

  const itemsSeleccionados = useMemo(
    () =>
      Object.entries(cantidades)
        .map(([productoId, cantidad]) => ({ productoId: Number(productoId), cantidad: Number(cantidad) }))
        .filter((i) => i.cantidad > 0),
    [cantidades],
  );

  const totalDevolucion = useMemo(() => {
    if (!venta) return 0;
    return itemsSeleccionados.reduce((acc, item) => {
      const detalle = venta.detalles?.find((d) => d.productoId === item.productoId);
      return acc + (detalle ? Number(detalle.precioUnitario) * item.cantidad : 0);
    }, 0);
  }, [venta, itemsSeleccionados]);

  const guardar = async (event) => {
    event.preventDefault();
    setFormError('');
    if (!ventaId) {
      setFormError('Seleccione una venta');
      return;
    }
    if (itemsSeleccionados.length === 0) {
      setFormError('Indique al menos un producto y cantidad a devolver');
      return;
    }
    if (!motivo.trim()) {
      setFormError('El motivo es obligatorio');
      return;
    }
    setGuardando(true);
    try {
      await devolucionService.registrar({
        ventaId: Number(ventaId),
        motivo,
        items: itemsSeleccionados,
      });
      setModalOpen(false);
      await cargar();
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Devoluciones"
        subtitle="Registro de devoluciones con reintegro de inventario."
        actions={
          <button className="btn-primary" onClick={abrirModal}>
            <Plus size={16} /> Nueva devolucion
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : devoluciones.length === 0 ? (
          <EmptyState icon={RotateCcw} text="No hay devoluciones registradas" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">#</th>
                  <th className="th">Fecha</th>
                  <th className="th">Venta</th>
                  <th className="th">Motivo</th>
                  <th className="th">Productos</th>
                  <th className="th">Registrado por</th>
                  <th className="th">Total devuelto</th>
                </tr>
              </thead>
              <tbody>
                {devoluciones.map((d) => (
                  <tr key={d.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td text-xs text-slate-400">#{d.id}</td>
                    <td className="td whitespace-nowrap text-xs">{dateTime(d.fecha)}</td>
                    <td className="td font-mono text-xs">{d.numeroVenta}</td>
                    <td className="td text-slate-600">{d.motivo}</td>
                    <td className="td">
                      <div className="flex flex-wrap gap-1">
                        {d.detalles?.map((det, i) => (
                          <Badge key={i} color="blue">
                            {det.productoNombre} x{det.cantidad}
                          </Badge>
                        ))}
                      </div>
                    </td>
                    <td className="td text-slate-500">{d.usuarioNombre}</td>
                    <td className="td font-semibold">{money(d.total)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Nueva devolucion"
        size="lg"
        footer={
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div className="text-sm">
              <span className="text-slate-500">Total a devolver: </span>
              <span className="text-lg font-bold text-slate-900">{money(totalDevolucion)}</span>
            </div>
            <div className="flex justify-end gap-2">
              <button className="btn-outline" onClick={() => setModalOpen(false)}>
                Cancelar
              </button>
              <button className="btn-primary" form="devolucion-form" type="submit" disabled={guardando}>
                {guardando ? 'Registrando...' : 'Registrar devolucion'}
              </button>
            </div>
          </div>
        }
      >
        <form id="devolucion-form" onSubmit={guardar} className="space-y-4">
          {formError && <Alert type="error">{formError}</Alert>}
          <Field label="Venta *">
            <select className="input" value={ventaId} onChange={(e) => seleccionarVenta(e.target.value)} required>
              <option value="">Seleccione una venta</option>
              {ventas.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.numeroVenta} · {dateTime(v.fechaVenta)} · {money(v.total)}
                </option>
              ))}
            </select>
          </Field>

          {venta && (
            <div className="rounded-lg border border-slate-200">
              <div className="flex items-center gap-2 border-b border-slate-200 bg-slate-50 px-3 py-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <FileText size={14} /> Productos de la venta
              </div>
              <div className="divide-y divide-slate-100">
                {venta.detalles?.map((d) => (
                  <div key={d.productoId} className="flex items-center justify-between gap-3 px-3 py-2">
                    <div>
                      <p className="text-sm font-medium text-slate-800">{d.productoNombre}</p>
                      <p className="text-xs text-slate-400">
                        Vendidos: {d.cantidad} · {money(d.precioUnitario)}
                      </p>
                    </div>
                    <input
                      type="number"
                      min="0"
                      max={d.cantidad}
                      className="input w-24"
                      value={cantidades[d.productoId] ?? ''}
                      placeholder="0"
                      onChange={(e) =>
                        setCantidades((prev) => ({ ...prev, [d.productoId]: e.target.value }))
                      }
                    />
                  </div>
                ))}
              </div>
            </div>
          )}

          <Field label="Motivo *">
            <textarea
              className="input"
              rows={2}
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              placeholder="Motivo de la devolucion"
            />
          </Field>
        </form>
      </Modal>
    </div>
  );
}
