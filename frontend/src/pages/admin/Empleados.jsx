import { useEffect, useState } from 'react';
import { Plus, Pencil, Power, Users } from 'lucide-react';
import { PageHeader, Modal, Field, Badge, Loading, Alert, EmptyState, SearchInput } from '../../components/ui';
import { usuarioService } from '../../services/usuarioService';
import { getErrorMessage } from '../../api/axios';

const formInicial = {
  nombre: '',
  documento: '',
  telefono: '',
  correo: '',
  usuario: '',
  contrasena: '',
  rol: 'EMPLEADO',
  estado: true,
};

export default function Empleados() {
  const [usuarios, setUsuarios] = useState([]);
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
      setUsuarios(await usuarioService.listar());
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

  const abrirEditar = (usuario) => {
    setEditando(usuario);
    setForm({
      nombre: usuario.nombre,
      documento: usuario.documento || '',
      telefono: usuario.telefono || '',
      correo: usuario.correo,
      usuario: usuario.usuario,
      contrasena: '',
      rol: usuario.rol,
      estado: Boolean(usuario.estado),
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
        await usuarioService.actualizar(editando.id, form);
      } else {
        await usuarioService.crear(form);
      }
      setModalOpen(false);
      await cargar();
    } catch (err) {
      setFormError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  const alternar = async (usuario) => {
    try {
      await usuarioService.cambiarEstado(usuario.id, !usuario.estado);
      await cargar();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const filtrados = usuarios.filter((u) =>
    `${u.nombre} ${u.usuario} ${u.correo} ${u.documento || ''}`.toLowerCase().includes(texto.toLowerCase()),
  );

  return (
    <div>
      <PageHeader
        title="Empleados y usuarios"
        subtitle="Administra el personal y sus permisos de acceso."
        actions={
          <button className="btn-primary" onClick={abrirCrear}>
            <Plus size={16} /> Nuevo usuario
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 p-4">
        <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por nombre, usuario, correo o documento" className="max-w-md" />
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : filtrados.length === 0 ? (
          <EmptyState icon={Users} text="No hay usuarios registrados" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Nombre</th>
                  <th className="th">Documento</th>
                  <th className="th">Usuario</th>
                  <th className="th">Contacto</th>
                  <th className="th">Rol</th>
                  <th className="th">Estado</th>
                  <th className="th text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {filtrados.map((u) => (
                  <tr key={u.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td font-semibold text-slate-800">{u.nombre}</td>
                    <td className="td font-mono text-xs">{u.documento || '-'}</td>
                    <td className="td">
                      <p className="font-mono text-xs">{u.usuario}</p>
                      <p className="text-xs text-slate-400">{u.correo}</p>
                    </td>
                    <td className="td text-slate-500">{u.telefono || '-'}</td>
                    <td className="td">
                      <Badge color={u.rol === 'ADMIN' ? 'violet' : 'blue'}>{u.rol}</Badge>
                    </td>
                    <td className="td">
                      <Badge color={u.estado ? 'green' : 'slate'}>{u.estado ? 'Activo' : 'Inactivo'}</Badge>
                    </td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => abrirEditar(u)} title="Editar">
                          <Pencil size={15} />
                        </button>
                        <button className="btn-ghost btn-sm" onClick={() => alternar(u)} title="Activar/Desactivar">
                          <Power size={15} className={u.estado ? 'text-amber-600' : 'text-emerald-600'} />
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
        title={editando ? `Editar usuario · ${editando.usuario}` : 'Nuevo usuario'}
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setModalOpen(false)}>
              Cancelar
            </button>
            <button className="btn-primary" form="usuario-form" type="submit" disabled={guardando}>
              {guardando ? 'Guardando...' : 'Guardar'}
            </button>
          </div>
        }
      >
        <form id="usuario-form" onSubmit={guardar} className="grid gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2">
              <Alert type="error">{formError}</Alert>
            </div>
          )}
          <Field label="Nombre completo *">
            <input className="input" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} required />
          </Field>
          <Field label="Documento">
            <input className="input" value={form.documento} onChange={(e) => setForm({ ...form, documento: e.target.value })} />
          </Field>
          <Field label="Telefono">
            <input className="input" value={form.telefono} onChange={(e) => setForm({ ...form, telefono: e.target.value })} />
          </Field>
          <Field label="Correo *">
            <input type="email" className="input" value={form.correo} onChange={(e) => setForm({ ...form, correo: e.target.value })} required />
          </Field>
          <Field label="Usuario *">
            <input className="input" value={form.usuario} onChange={(e) => setForm({ ...form, usuario: e.target.value })} required />
          </Field>
          <Field label={editando ? 'Contrasena (opcional)' : 'Contrasena *'}>
            <input
              type="password"
              className="input"
              value={form.contrasena}
              onChange={(e) => setForm({ ...form, contrasena: e.target.value })}
              required={!editando}
              minLength={10}
              maxLength={72}
              placeholder={editando ? 'Dejar vacio para conservar' : 'Min. 10: mayuscula, minuscula, numero y simbolo'}
            />
          </Field>
          <Field label="Rol *">
            <select className="input" value={form.rol} onChange={(e) => setForm({ ...form, rol: e.target.value })}>
              <option value="EMPLEADO">Empleado</option>
              <option value="ADMIN">Administrador</option>
            </select>
          </Field>
          <Field label="Estado">
            <label className="flex items-center gap-2 pt-2 text-sm">
              <input type="checkbox" checked={form.estado} onChange={(e) => setForm({ ...form, estado: e.target.checked })} className="h-4 w-4" />
              Usuario activo
            </label>
          </Field>
        </form>
      </Modal>
    </div>
  );
}
