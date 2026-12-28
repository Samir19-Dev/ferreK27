import { useEffect, useState } from 'react';
import { Plus, Pencil, Power, Tags } from 'lucide-react';
import { PageHeader, Modal, Field, Badge, Loading, Alert, EmptyState, SearchInput } from '../../components/ui';
import { categoriaService } from '../../services/catalogoService';
import { getErrorMessage } from '../../api/axios';

export default function Categorias() {
  const [categorias, setCategorias] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [texto, setTexto] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editando, setEditando] = useState(null);
  const [form, setForm] = useState({ nombre: '', descripcion: '', estado: true });
  const [guardando, setGuardando] = useState(false);
  const [formError, setFormError] = useState('');

  const cargar = async () => {
    setLoading(true);
    setError('');
    try {
      setCategorias(await categoriaService.listar());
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
    setForm({ nombre: '', descripcion: '', estado: true });
    setFormError('');
    setModalOpen(true);
  };

  const abrirEditar = (categoria) => {
    setEditando(categoria);
    setForm({ nombre: categoria.nombre, descripcion: categoria.descripcion || '', estado: Boolean(categoria.estado) });
    setFormError('');
    setModalOpen(true);
  };

  const guardar = async (event) => {
    event.preventDefault();
    setGuardando(true);
    setFormError('');
    try {
      if (editando) {
        await categoriaService.actualizar(editando.id, form);
      } else {
        await categoriaService.crear(form);
      }
      setModalOpen(false);
      await cargar();
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  const alternar = async (categoria) => {
    try {
      await categoriaService.cambiarEstado(categoria.id, !categoria.estado);
      await cargar();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const filtradas = categorias.filter((c) =>
    `${c.nombre} ${c.descripcion || ''}`.toLowerCase().includes(texto.toLowerCase()),
  );

  return (
    <div>
      <PageHeader
        title="Categorias"
        subtitle="Agrupacion de productos por tipo."
        actions={
          <button className="btn-primary" onClick={abrirCrear}>
            <Plus size={16} /> Nueva categoria
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <SearchInput value={texto} onChange={setTexto} placeholder="Buscar categoria" className="max-w-md" />
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : filtradas.length === 0 ? (
          <EmptyState icon={Tags} text="No hay categorias" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Nombre</th>
                  <th className="th">Descripcion</th>
                  <th className="th">Estado</th>
                  <th className="th text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {filtradas.map((c) => (
                  <tr key={c.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td font-semibold text-slate-800">{c.nombre}</td>
                    <td className="td text-slate-500">{c.descripcion || '-'}</td>
                    <td className="td">
                      <Badge color={c.estado ? 'green' : 'slate'}>{c.estado ? 'Activa' : 'Inactiva'}</Badge>
                    </td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => abrirEditar(c)} title="Editar">
                          <Pencil size={15} />
                        </button>
                        <button className="btn-ghost btn-sm" onClick={() => alternar(c)} title="Activar/Desactivar">
                          <Power size={15} className={c.estado ? 'text-amber-600' : 'text-emerald-600'} />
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
        title={editando ? 'Editar categoria' : 'Nueva categoria'}
        size="sm"
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setModalOpen(false)}>
              Cancelar
            </button>
            <button className="btn-primary" form="categoria-form" type="submit" disabled={guardando}>
              {guardando ? 'Guardando...' : 'Guardar'}
            </button>
          </div>
        }
      >
        <form id="categoria-form" onSubmit={guardar} className="space-y-4">
          {formError && <Alert type="error">{formError}</Alert>}
          <Field label="Nombre *">
            <input className="input" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} required />
          </Field>
          <Field label="Descripcion">
            <textarea className="input" rows={3} value={form.descripcion} onChange={(e) => setForm({ ...form, descripcion: e.target.value })} />
          </Field>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={form.estado} onChange={(e) => setForm({ ...form, estado: e.target.checked })} className="h-4 w-4" />
            Categoria activa
          </label>
        </form>
      </Modal>
    </div>
  );
}
