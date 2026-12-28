import { useEffect, useState } from 'react';
import { Plus, Boxes, SlidersHorizontal } from 'lucide-react';
import { PageHeader, Modal, Field, Badge, Loading, Alert, EmptyState } from '../../components/ui';
import { inventarioService } from '../../services/inventarioService';
import { productoService } from '../../services/catalogoService';
import { dateTime, number } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const tipoColor = {
  ENTRADA: 'green',
  SALIDA: 'red',
  AJUSTE: 'amber',
  DEVOLUCION: 'blue',
};

export default function Inventario() {
  const [movimientos, setMovimientos] = useState([]);
  const [productos, setProductos] = useState([]);
  const [productoFiltro, setProductoFiltro] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({ productoId: '', nuevaCantidad: '', motivo: '' });
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      setMovimientos(await inventarioService.movimientos(productoFiltro || undefined));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    productoService.listar().then(setProductos).catch(() => {});
  }, []);

  useEffect(() => {
    cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [productoFiltro]);

  const productoSeleccionado = productos.find((p) => String(p.id) === String(form.productoId));

  const abrirModal = () => {
    setForm({ productoId: '', nuevaCantidad: '', motivo: '' });
    setFormError('');
    setModalOpen(true);
  };

  const guardar = async (event) => {
    event.preventDefault();
    setFormError('');
    setGuardando(true);
    try {
      await inventarioService.ajustar({
        productoId: Number(form.productoId),
        nuevaCantidad: Number(form.nuevaCantidad),
        motivo: form.motivo,
      });
      setModalOpen(false);
      await cargar();
      productoService.listar().then(setProductos).catch(() => {});
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Inventario"
        subtitle="Movimientos y ajustes de stock de todos los productos."
        actions={
          <button className="btn-primary" onClick={abrirModal}>
            <SlidersHorizontal size={16} /> Ajuste de inventario
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <div className="max-w-md">
          <label className="label">Filtrar por producto</label>
          <select className="input" value={productoFiltro} onChange={(e) => setProductoFiltro(e.target.value)}>
            <option value="">Todos los productos</option>
            {productos.map((p) => (
              <option key={p.id} value={p.id}>
                {p.codigo} - {p.nombre}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : movimientos.length === 0 ? (
          <EmptyState icon={Boxes} text="No hay movimientos de inventario" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Fecha</th>
                  <th className="th">Producto</th>
                  <th className="th">Tipo</th>
                  <th className="th">Anterior</th>
                  <th className="th">Movimiento</th>
                  <th className="th">Final</th>
                  <th className="th">Motivo</th>
                  <th className="th">Usuario</th>
                </tr>
              </thead>
              <tbody>
                {movimientos.map((m) => (
                  <tr key={m.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td whitespace-nowrap text-xs">{dateTime(m.fechaMovimiento)}</td>
                    <td className="td">
                      <p className="font-semibold text-slate-800">{m.productoNombre}</p>
                      <p className="font-mono text-[10px] text-slate-400">{m.productoCodigo}</p>
                    </td>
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

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Ajuste de inventario"
        size="sm"
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setModalOpen(false)}>
              Cancelar
            </button>
            <button className="btn-primary" form="ajuste-form" type="submit" disabled={guardando}>
              {guardando ? 'Guardando...' : 'Aplicar ajuste'}
            </button>
          </div>
        }
      >
        <form id="ajuste-form" onSubmit={guardar} className="space-y-4">
          {formError && <Alert type="error">{formError}</Alert>}
          <Field label="Producto *">
            <select
              className="input"
              value={form.productoId}
              onChange={(e) => setForm({ ...form, productoId: e.target.value })}
              required
            >
              <option value="">Seleccione un producto</option>
              {productos.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.codigo} - {p.nombre}
                </option>
              ))}
            </select>
          </Field>
          {productoSeleccionado && (
            <p className="rounded-lg bg-slate-50 px-3 py-2 text-sm text-slate-600">
              Stock actual: <strong>{number(productoSeleccionado.stock)}</strong> {productoSeleccionado.unidadMedida}
            </p>
          )}
          <Field label="Nueva cantidad *" hint="El stock quedara exactamente en este valor.">
            <input
              type="number"
              min="0"
              className="input"
              value={form.nuevaCantidad}
              onChange={(e) => setForm({ ...form, nuevaCantidad: e.target.value })}
              required
            />
          </Field>
          <Field label="Motivo">
            <textarea
              className="input"
              rows={2}
              placeholder="Producto dañado, perdida, conteo fisico, correccion..."
              value={form.motivo}
              onChange={(e) => setForm({ ...form, motivo: e.target.value })}
            />
          </Field>
        </form>
      </Modal>
    </div>
  );
}
