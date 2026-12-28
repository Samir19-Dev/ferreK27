import { useEffect, useMemo, useState } from 'react';
import { Plus, Trash2, Eye, ShoppingCart } from 'lucide-react';
import { PageHeader, Modal, Field, Loading, Alert, EmptyState } from '../../components/ui';
import { compraService } from '../../services/inventarioService';
import { proveedorService, productoService } from '../../services/catalogoService';
import { money, dateTime } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const lineaVacia = { productoId: '', cantidad: '1', precioCompra: '' };

export default function Compras() {
  const [compras, setCompras] = useState([]);
  const [proveedores, setProveedores] = useState([]);
  const [productos, setProductos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [detalle, setDetalle] = useState(null);
  const [proveedorId, setProveedorId] = useState('');
  const [impuesto, setImpuesto] = useState('0');
  const [observacion, setObservacion] = useState('');
  const [lineas, setLineas] = useState([{ ...lineaVacia }]);
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      setCompras(await compraService.listar());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargar();
    proveedorService.listar(true).then(setProveedores).catch(() => {});
    productoService.listar({ estado: true }).then(setProductos).catch(() => {});
  }, []);

  const totales = useMemo(() => {
    const subtotal = lineas.reduce(
      (acc, l) => acc + Number(l.cantidad || 0) * Number(l.precioCompra || 0),
      0,
    );
    return { subtotal, total: subtotal + Number(impuesto || 0) };
  }, [lineas, impuesto]);

  const abrirModal = () => {
    setProveedorId('');
    setImpuesto('0');
    setObservacion('');
    setLineas([{ ...lineaVacia }]);
    setFormError('');
    setModalOpen(true);
  };

  const cambiarLinea = (index, campo, valor) => {
    setLineas((prev) => {
      const copia = [...prev];
      copia[index] = { ...copia[index], [campo]: valor };
      if (campo === 'productoId') {
        const producto = productos.find((p) => String(p.id) === String(valor));
        if (producto) {
          copia[index].precioCompra = producto.precioCompra ?? '';
        }
      }
      return copia;
    });
  };

  const agregarLinea = () => setLineas((prev) => [...prev, { ...lineaVacia }]);
  const quitarLinea = (index) => setLineas((prev) => prev.filter((_, i) => i !== index));

  const guardar = async (event) => {
    event.preventDefault();
    setFormError('');
    const items = lineas
      .filter((l) => l.productoId && Number(l.cantidad) > 0)
      .map((l) => ({
        productoId: Number(l.productoId),
        cantidad: Number(l.cantidad),
        precioCompra: Number(l.precioCompra || 0),
      }));
    if (!proveedorId) {
      setFormError('Seleccione un proveedor');
      return;
    }
    if (items.length === 0) {
      setFormError('Agregue al menos un producto');
      return;
    }
    setGuardando(true);
    try {
      await compraService.registrar({
        proveedorId: Number(proveedorId),
        impuesto: Number(impuesto || 0),
        observacion,
        items,
      });
      setModalOpen(false);
      await cargar();
      productoService.listar({ estado: true }).then(setProductos).catch(() => {});
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Compras"
        subtitle="Registro de compras a proveedores y entradas de inventario."
        actions={
          <button className="btn-primary" onClick={abrirModal}>
            <Plus size={16} /> Nueva compra
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : compras.length === 0 ? (
          <EmptyState icon={ShoppingCart} text="No hay compras registradas" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Numero</th>
                  <th className="th">Fecha</th>
                  <th className="th">Proveedor</th>
                  <th className="th">Registrado por</th>
                  <th className="th">Subtotal</th>
                  <th className="th">Impuesto</th>
                  <th className="th">Total</th>
                  <th className="th text-right">Detalle</th>
                </tr>
              </thead>
              <tbody>
                {compras.map((c) => (
                  <tr key={c.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td font-mono text-xs font-semibold">{c.numeroCompra}</td>
                    <td className="td">{dateTime(c.fechaCompra)}</td>
                    <td className="td">{c.proveedorNombre}</td>
                    <td className="td text-slate-500">{c.usuarioNombre}</td>
                    <td className="td">{money(c.subtotal)}</td>
                    <td className="td">{money(c.impuesto)}</td>
                    <td className="td font-semibold">{money(c.total)}</td>
                    <td className="td text-right">
                      <button className="btn-ghost btn-sm" onClick={() => setDetalle(c)}>
                        <Eye size={15} />
                      </button>
                    </td>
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
        title="Nueva compra"
        size="lg"
        footer={
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div className="text-sm">
              <span className="text-slate-500">Total: </span>
              <span className="text-lg font-bold text-slate-900">{money(totales.total)}</span>
            </div>
            <div className="flex justify-end gap-2">
              <button className="btn-outline" onClick={() => setModalOpen(false)}>
                Cancelar
              </button>
              <button className="btn-primary" form="compra-form" type="submit" disabled={guardando}>
                {guardando ? 'Registrando...' : 'Registrar compra'}
              </button>
            </div>
          </div>
        }
      >
        <form id="compra-form" onSubmit={guardar} className="space-y-4">
          {formError && <Alert type="error">{formError}</Alert>}
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Proveedor *">
              <select className="input" value={proveedorId} onChange={(e) => setProveedorId(e.target.value)} required>
                <option value="">Seleccione un proveedor</option>
                {proveedores.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nombre}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Impuesto total">
              <input type="number" step="0.01" min="0" className="input" value={impuesto} onChange={(e) => setImpuesto(e.target.value)} />
            </Field>
          </div>

          <div>
            <div className="mb-2 flex items-center justify-between">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Productos</p>
              <button type="button" className="btn-outline btn-sm" onClick={agregarLinea}>
                <Plus size={14} /> Agregar
              </button>
            </div>
            <div className="space-y-2">
              {lineas.map((linea, index) => (
                <div key={index} className="grid grid-cols-12 items-end gap-2 rounded-lg border border-slate-200 bg-slate-50 p-2">
                  <div className="col-span-12 sm:col-span-5">
                    <select
                      className="input"
                      value={linea.productoId}
                      onChange={(e) => cambiarLinea(index, 'productoId', e.target.value)}
                    >
                      <option value="">Producto</option>
                      {productos.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.codigo} - {p.nombre}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-span-4 sm:col-span-2">
                    <input
                      type="number"
                      min="1"
                      className="input"
                      placeholder="Cant."
                      value={linea.cantidad}
                      onChange={(e) => cambiarLinea(index, 'cantidad', e.target.value)}
                    />
                  </div>
                  <div className="col-span-5 sm:col-span-3">
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      className="input"
                      placeholder="Precio compra"
                      value={linea.precioCompra}
                      onChange={(e) => cambiarLinea(index, 'precioCompra', e.target.value)}
                    />
                  </div>
                  <div className="col-span-2 flex justify-end sm:col-span-1">
                    <button type="button" className="btn-ghost btn-sm text-rose-600" onClick={() => quitarLinea(index)}>
                      <Trash2 size={15} />
                    </button>
                  </div>
                  <div className="col-span-12 text-right text-xs text-slate-500 sm:col-span-1">
                    {money(Number(linea.cantidad || 0) * Number(linea.precioCompra || 0))}
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="rounded-lg bg-slate-50 p-3 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-500">Subtotal</span>
              <span>{money(totales.subtotal)}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">Impuesto</span>
              <span>{money(impuesto)}</span>
            </div>
            <div className="mt-1 flex justify-between border-t border-slate-200 pt-1 font-bold">
              <span>Total</span>
              <span>{money(totales.total)}</span>
            </div>
          </div>

          <Field label="Observacion">
            <textarea className="input" rows={2} value={observacion} onChange={(e) => setObservacion(e.target.value)} />
          </Field>
        </form>
      </Modal>

      <Modal open={Boolean(detalle)} onClose={() => setDetalle(null)} title={`Compra ${detalle?.numeroCompra || ''}`}>
        {detalle && (
          <div>
            <div className="mb-3 grid gap-1 text-sm text-slate-600 sm:grid-cols-2">
              <p>
                <span className="text-slate-400">Proveedor: </span>
                {detalle.proveedorNombre}
              </p>
              <p>
                <span className="text-slate-400">Fecha: </span>
                {dateTime(detalle.fechaCompra)}
              </p>
              <p>
                <span className="text-slate-400">Registrado por: </span>
                {detalle.usuarioNombre}
              </p>
              <p>
                <span className="text-slate-400">Observacion: </span>
                {detalle.observacion || '-'}
              </p>
            </div>
            <div className="table-wrap rounded-lg border border-slate-200">
              <table className="w-full">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="th">Producto</th>
                    <th className="th">Cant.</th>
                    <th className="th">P. compra</th>
                    <th className="th">Subtotal</th>
                  </tr>
                </thead>
                <tbody>
                  {detalle.detalles?.map((d, i) => (
                    <tr key={i} className="border-t border-slate-100">
                      <td className="td">{d.productoNombre}</td>
                      <td className="td">{d.cantidad}</td>
                      <td className="td">{money(d.precioCompra)}</td>
                      <td className="td">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="mt-3 flex justify-end gap-6 text-sm">
              <span className="text-slate-500">Subtotal: {money(detalle.subtotal)}</span>
              <span className="text-slate-500">Impuesto: {money(detalle.impuesto)}</span>
              <span className="font-bold">Total: {money(detalle.total)}</span>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
