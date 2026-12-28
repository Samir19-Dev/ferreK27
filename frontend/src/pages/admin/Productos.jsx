import { useEffect, useMemo, useState } from 'react';
import { Plus, Pencil, Trash2, Power, Package, AlertTriangle } from 'lucide-react';
import {
  PageHeader,
  Modal,
  Field,
  Badge,
  Loading,
  Alert,
  EmptyState,
  SearchInput,
} from '../../components/ui';
import { productoService, categoriaService, proveedorService } from '../../services/catalogoService';
import { money } from '../../utils/format';
import { getErrorMessage } from '../../api/axios';

const formInicial = {
  codigo: '',
  codigoBarras: '',
  nombre: '',
  descripcion: '',
  categoriaId: '',
  proveedorId: '',
  marca: '',
  unidadMedida: 'UNIDAD',
  precioCompra: '',
  precioVenta: '',
  stock: '0',
  stockMinimo: '0',
  impuesto: '0',
  imagen: '',
  estado: true,
};

const unidades = ['UNIDAD', 'CAJA', 'PAQUETE', 'METRO', 'KILO', 'LITRO', 'GALON', 'ROLLO'];

export default function Productos() {
  const [productos, setProductos] = useState([]);
  const [categorias, setCategorias] = useState([]);
  const [proveedores, setProveedores] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [texto, setTexto] = useState('');
  const [categoriaId, setCategoriaId] = useState('');
  const [estado, setEstado] = useState('');
  const [stockBajo, setStockBajo] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editando, setEditando] = useState(null);
  const [form, setForm] = useState(formInicial);
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');
  const [confirmar, setConfirmar] = useState(null);

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await productoService.listar({
        texto: texto || undefined,
        categoriaId: categoriaId || undefined,
        estado: estado === '' ? undefined : estado === 'true',
        stockBajo,
      });
      setProductos(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    categoriaService.listar().then(setCategorias).catch(() => {});
    proveedorService.listar().then(setProveedores).catch(() => {});
  }, []);

  useEffect(() => {
    const timer = setTimeout(cargar, 250);
    return () => clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [texto, categoriaId, estado, stockBajo]);

  const abrirCrear = () => {
    setEditando(null);
    setForm(formInicial);
    setFormError('');
    setModalOpen(true);
  };

  const abrirEditar = (producto) => {
    setEditando(producto);
    setForm({
      codigo: producto.codigo || '',
      codigoBarras: producto.codigoBarras || '',
      nombre: producto.nombre || '',
      descripcion: producto.descripcion || '',
      categoriaId: producto.categoriaId || '',
      proveedorId: producto.proveedorId || '',
      marca: producto.marca || '',
      unidadMedida: producto.unidadMedida || 'UNIDAD',
      precioCompra: producto.precioCompra ?? '',
      precioVenta: producto.precioVenta ?? '',
      stock: producto.stock ?? 0,
      stockMinimo: producto.stockMinimo ?? 0,
      impuesto: producto.impuesto ?? 0,
      imagen: producto.imagen || '',
      estado: Boolean(producto.estado),
    });
    setFormError('');
    setModalOpen(true);
  };

  const cambiar = (campo, valor) => setForm((prev) => ({ ...prev, [campo]: valor }));

  const guardar = async (event) => {
    event.preventDefault();
    setFormError('');
    setGuardando(true);
    try {
      const payload = {
        ...form,
        categoriaId: form.categoriaId ? Number(form.categoriaId) : null,
        proveedorId: form.proveedorId ? Number(form.proveedorId) : null,
        precioCompra: Number(form.precioCompra || 0),
        precioVenta: Number(form.precioVenta || 0),
        stock: Number(form.stock || 0),
        stockMinimo: Number(form.stockMinimo || 0),
        impuesto: Number(form.impuesto || 0),
        estado: Boolean(form.estado),
      };
      if (editando) {
        await productoService.actualizar(editando.id, payload);
      } else {
        await productoService.crear(payload);
      }
      setModalOpen(false);
      await cargar();
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  const ejecutarConfirmacion = async () => {
    if (!confirmar) return;
    try {
      if (confirmar.tipo === 'estado') {
        await productoService.cambiarEstado(confirmar.producto.id, !confirmar.producto.estado);
      } else {
        await productoService.eliminar(confirmar.producto.id);
      }
      setConfirmar(null);
      await cargar();
    } catch (err) {
      setError(getErrorMessage(err));
      setConfirmar(null);
    }
  };

  const resumen = useMemo(
    () => ({
      total: productos.length,
      bajos: productos.filter((p) => p.stockBajo).length,
    }),
    [productos],
  );

  return (
    <div>
      <PageHeader
        title="Productos"
        subtitle="Catalogo de productos, precios y niveles de stock."
        actions={
          <button type="button" className="btn-primary" onClick={abrirCrear}>
            <Plus size={16} /> Nuevo producto
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
          <SearchInput
            value={texto}
            onChange={setTexto}
            placeholder="Buscar por codigo, barras, nombre o marca"
            className="xl:col-span-2"
          />
          <select className="input" value={categoriaId} onChange={(e) => setCategoriaId(e.target.value)}>
            <option value="">Todas las categorias</option>
            {categorias.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombre}
              </option>
            ))}
          </select>
          <div className="flex gap-2">
            <select className="input" value={estado} onChange={(e) => setEstado(e.target.value)}>
              <option value="">Todos los estados</option>
              <option value="true">Activos</option>
              <option value="false">Inactivos</option>
            </select>
            <button
              type="button"
              onClick={() => setStockBajo((v) => !v)}
              className={`btn shrink-0 ${stockBajo ? 'bg-amber-500 text-slate-900' : 'border border-slate-300 bg-white text-slate-600'}`}
            >
              <AlertTriangle size={16} /> Stock bajo
            </button>
          </div>
        </div>
        <div className="mt-3 flex flex-wrap gap-4 text-xs text-slate-500">
          <span>
            Resultados: <strong className="text-slate-700">{resumen.total}</strong>
          </span>
          <span>
            Con stock bajo: <strong className="text-amber-700">{resumen.bajos}</strong>
          </span>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : productos.length === 0 ? (
          <EmptyState icon={Package} text="No se encontraron productos" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Codigo</th>
                  <th className="th">Producto</th>
                  <th className="th">Categoria</th>
                  <th className="th">Stock</th>
                  <th className="th">P. compra</th>
                  <th className="th">P. venta</th>
                  <th className="th">Estado</th>
                  <th className="th text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {productos.map((p) => (
                  <tr key={p.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td">
                      <p className="font-mono text-xs text-slate-700">{p.codigo}</p>
                      {p.codigoBarras && <p className="font-mono text-[10px] text-slate-400">{p.codigoBarras}</p>}
                    </td>
                    <td className="td">
                      <p className="font-semibold text-slate-800">{p.nombre}</p>
                      <p className="text-xs text-slate-400">
                        {[p.marca, p.unidadMedida].filter(Boolean).join(' · ')}
                      </p>
                    </td>
                    <td className="td">{p.categoriaNombre || '-'}</td>
                    <td className="td">
                      <Badge color={p.stock === 0 ? 'red' : p.stockBajo ? 'amber' : 'green'}>{p.stock}</Badge>
                      <span className="ml-1 text-[10px] text-slate-400">min {p.stockMinimo}</span>
                    </td>
                    <td className="td">{money(p.precioCompra)}</td>
                    <td className="td font-semibold">{money(p.precioVenta)}</td>
                    <td className="td">
                      <Badge color={p.estado ? 'green' : 'slate'}>{p.estado ? 'Activo' : 'Inactivo'}</Badge>
                    </td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => abrirEditar(p)} title="Editar">
                          <Pencil size={15} />
                        </button>
                        <button
                          className="btn-ghost btn-sm"
                          onClick={() => setConfirmar({ tipo: 'estado', producto: p })}
                          title={p.estado ? 'Desactivar' : 'Activar'}
                        >
                          <Power size={15} className={p.estado ? 'text-amber-600' : 'text-emerald-600'} />
                        </button>
                        <button
                          className="btn-ghost btn-sm"
                          onClick={() => setConfirmar({ tipo: 'eliminar', producto: p })}
                          title="Eliminar"
                        >
                          <Trash2 size={15} className="text-rose-600" />
                        </button>
                      </div>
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
        title={editando ? `Editar producto · ${editando.nombre}` : 'Nuevo producto'}
        size="lg"
        footer={
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-outline" onClick={() => setModalOpen(false)}>
              Cancelar
            </button>
            <button type="submit" form="producto-form" className="btn-primary" disabled={guardando}>
              {guardando ? 'Guardando...' : 'Guardar producto'}
            </button>
          </div>
        }
      >
        <form id="producto-form" onSubmit={guardar} className="space-y-4">
          {formError && <Alert type="error">{formError}</Alert>}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Field label="Codigo interno *">
              <input className="input" value={form.codigo} onChange={(e) => cambiar('codigo', e.target.value)} required />
            </Field>
            <Field label="Codigo de barras">
              <input className="input" value={form.codigoBarras} onChange={(e) => cambiar('codigoBarras', e.target.value)} />
            </Field>
            <Field label="Nombre *">
              <input className="input" value={form.nombre} onChange={(e) => cambiar('nombre', e.target.value)} required />
            </Field>
            <Field label="Categoria">
              <select className="input" value={form.categoriaId} onChange={(e) => cambiar('categoriaId', e.target.value)}>
                <option value="">Sin categoria</option>
                {categorias.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Proveedor">
              <select className="input" value={form.proveedorId} onChange={(e) => cambiar('proveedorId', e.target.value)}>
                <option value="">Sin proveedor</option>
                {proveedores.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nombre}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Marca">
              <input className="input" value={form.marca} onChange={(e) => cambiar('marca', e.target.value)} />
            </Field>
            <Field label="Unidad de medida">
              <select className="input" value={form.unidadMedida} onChange={(e) => cambiar('unidadMedida', e.target.value)}>
                {unidades.map((u) => (
                  <option key={u} value={u}>
                    {u}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Precio de compra *">
              <input type="number" step="0.01" min="0" className="input" value={form.precioCompra} onChange={(e) => cambiar('precioCompra', e.target.value)} required />
            </Field>
            <Field label="Precio de venta *">
              <input type="number" step="0.01" min="0" className="input" value={form.precioVenta} onChange={(e) => cambiar('precioVenta', e.target.value)} required />
            </Field>
            <Field
              label="Stock actual *"
              hint={editando ? 'El stock se ajusta desde Inventario para conservar el kardex.' : undefined}
            >
              <input
                type="number"
                min="0"
                className="input"
                value={form.stock}
                onChange={(e) => cambiar('stock', e.target.value)}
                disabled={Boolean(editando)}
                required
              />
            </Field>
            <Field label="Stock minimo *">
              <input type="number" min="0" className="input" value={form.stockMinimo} onChange={(e) => cambiar('stockMinimo', e.target.value)} required />
            </Field>
            <Field label="Impuesto (%)">
              <input type="number" step="0.01" min="0" className="input" value={form.impuesto} onChange={(e) => cambiar('impuesto', e.target.value)} />
            </Field>
            <Field label="Imagen (URL)" className="sm:col-span-2">
              <input className="input" value={form.imagen} onChange={(e) => cambiar('imagen', e.target.value)} placeholder="https://..." />
            </Field>
            <Field label="Estado">
              <label className="flex items-center gap-2 pt-2 text-sm">
                <input type="checkbox" checked={form.estado} onChange={(e) => cambiar('estado', e.target.checked)} className="h-4 w-4 rounded border-slate-300" />
                Producto activo
              </label>
            </Field>
            <Field label="Descripcion" className="sm:col-span-2 lg:col-span-3">
              <textarea className="input" rows={2} value={form.descripcion} onChange={(e) => cambiar('descripcion', e.target.value)} />
            </Field>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(confirmar)}
        onClose={() => setConfirmar(null)}
        title="Confirmar accion"
        size="sm"
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setConfirmar(null)}>
              Cancelar
            </button>
            <button className="btn-danger" onClick={ejecutarConfirmacion}>
              Confirmar
            </button>
          </div>
        }
      >
        {confirmar && (
          <p className="text-sm text-slate-600">
            {confirmar.tipo === 'eliminar'
              ? `Se eliminara el producto "${confirmar.producto.nombre}". Si tiene ventas registradas solo se desactivara.`
              : `Se ${confirmar.producto.estado ? 'desactivara' : 'activara'} el producto "${confirmar.producto.nombre}".`}
          </p>
        )}
      </Modal>
    </div>
  );
}
