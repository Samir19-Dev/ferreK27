import { useEffect, useState } from 'react';
import { Plus, Pencil, Power, Truck } from 'lucide-react';
import { PageHeader, Modal, Field, Badge, Loading, Alert, EmptyState, SearchInput } from '../../components/ui';
import { proveedorService } from '../../services/catalogoService';
import { getErrorMessage } from '../../api/axios';

const formInicial = { nombre: '', nit: '', telefono: '', correo: '', direccion: '', estado: true };

export default function Proveedores() {
  const [proveedores, setProveedores] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [texto, setTexto] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editando, setEditando] = useState(null);
  const [form, setForm] = useState(formInicial);
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      setProveedores(await proveedorService.listar());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargar();
  }, []);

  const abrirCrear = () => {
    setEditando(null);
    setForm(formInicial);
    setFormError('');
    setModalOpen(true);
  };

  const abrirEditar = (proveedor) => {
    setEditando(proveedor);
    setForm({
      nombre: proveedor.nombre,
      nit: proveedor.nit || '',
      telefono: proveedor.telefono || '',
      correo: proveedor.correo || '',
      direccion: proveedor.direccion || '',
      estado: Boolean(proveedor.estado),
    });
    setFormError('');
    setModalOpen(true);
  };

  const guardar = async (event) => {
    event.preventDefault();
    setGuardando(true);
    setFormError('');
    try {
      if (editando) {
        await proveedorService.actualizar(editando.id, form);
      } else {
        await proveedorService.crear(form);
      }
      setModalOpen(false);
      await cargar();
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  const alternar = async (proveedor) => {
    try {
      await proveedorService.cambiarEstado(proveedor.id, !proveedor.estado);
      await cargar();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const filtrados = proveedores.filter((p) =>
    `${p.nombre} ${p.nit || ''} ${p.correo || ''}`.toLowerCase().includes(texto.toLowerCase()),
  );

  return (
    <div>
      <PageHeader
        title="Proveedores"
        subtitle="Empresas que abastecen la ferreteria."
        actions={
          <button className="btn-primary" onClick={abrirCrear}>
            <Plus size={16} /> Nuevo proveedor
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por nombre, NIT o correo" className="max-w-md" />
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : filtrados.length === 0 ? (
          <EmptyState icon={Truck} text="No hay proveedores" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Proveedor</th>
                  <th className="th">NIT</th>
                  <th className="th">Contacto</th>
                  <th className="th">Direccion</th>
                  <th className="th">Estado</th>
                  <th className="th text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {filtrados.map((p) => (
                  <tr key={p.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td font-semibold text-slate-800">{p.nombre}</td>
                    <td className="td font-mono text-xs">{p.nit || '-'}</td>
                    <td className="td">
                      <p>{p.telefono || '-'}</p>
                      <p className="text-xs text-slate-400">{p.correo || ''}</p>
                    </td>
                    <td className="td text-slate-500">{p.direccion || '-'}</td>
                    <td className="td">
                      <Badge color={p.estado ? 'green' : 'slate'}>{p.estado ? 'Activo' : 'Inactivo'}</Badge>
                    </td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => abrirEditar(p)} title="Editar">
                          <Pencil size={15} />
                        </button>
                        <button className="btn-ghost btn-sm" onClick={() => alternar(p)} title="Activar/Desactivar">
                          <Power size={15} className={p.estado ? 'text-amber-600' : 'text-emerald-600'} />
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
        title={editando ? 'Editar proveedor' : 'Nuevo proveedor'}
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setModalOpen(false)}>
              Cancelar
            </button>
            <button className="btn-primary" form="proveedor-form" type="submit" disabled={guardando}>
              {guardando ? 'Guardando...' : 'Guardar'}
            </button>
          </div>
        }
      >
        <form id="proveedor-form" onSubmit={guardar} className="grid gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2">
              <Alert type="error">{formError}</Alert>
            </div>
          )}
          <Field label="Nombre *">
            <input className="input" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} required />
          </Field>
          <Field label="NIT">
            <input className="input" value={form.nit} onChange={(e) => setForm({ ...form, nit: e.target.value })} />
          </Field>
          <Field label="Telefono">
            <input className="input" value={form.telefono} onChange={(e) => setForm({ ...form, telefono: e.target.value })} />
          </Field>
          <Field label="Correo">
            <input type="email" className="input" value={form.correo} onChange={(e) => setForm({ ...form, correo: e.target.value })} />
          </Field>
          <Field label="Direccion" className="sm:col-span-2">
            <input className="input" value={form.direccion} onChange={(e) => setForm({ ...form, direccion: e.target.value })} />
          </Field>
          <label className="flex items-center gap-2 text-sm sm:col-span-2">
            <input type="checkbox" checked={form.estado} onChange={(e) => setForm({ ...form, estado: e.target.checked })} className="h-4 w-4" />
            Proveedor activo
          </label>
        </form>
      </Modal>
    </div>
  );
}
