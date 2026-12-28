import { useEffect, useState } from 'react';
import { Save, Settings, Store } from 'lucide-react';
import { PageHeader, Field, Loading, Alert } from '../../components/ui';
import { configuracionService } from '../../services/usuarioService';
import { getErrorMessage } from '../../api/axios';

const formInicial = {
  nombre: '',
  nit: '',
  direccion: '',
  telefono: '',
  correo: '',
  mensajeComprobante: '',
  impuestoPorDefecto: 0,
};

export default function Configuracion() {
  const [form, setForm] = useState(formInicial);
  const [loading, setLoading] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');
  const [ok, setOk] = useState('');

  useEffect(() => {
    configuracionService
      .obtener()
      .then((data) => setForm({ ...formInicial, ...data, impuestoPorDefecto: data.impuestoPorDefecto ?? 0 }))
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  const guardar = async (event) => {
    event.preventDefault();
    setError('');
    setOk('');
    setGuardando(true);
    try {
      await configuracionService.actualizar({
        ...form,
        impuestoPorDefecto: Number(form.impuestoPorDefecto || 0),
      });
      setOk('Configuracion guardada correctamente');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setGuardando(false);
    }
  };

  if (loading) return <Loading text="Cargando configuracion..." />;

  return (
    <div>
      <PageHeader
        title="Configuracion"
        subtitle="Datos de la ferreteria que aparecen en los comprobantes."
        actions={
          <button className="btn-primary" form="config-form" type="submit" disabled={guardando}>
            <Save size={16} /> {guardando ? 'Guardando...' : 'Guardar cambios'}
          </button>
        }
      />

      {error && <Alert type="error">{error}</Alert>}
      {ok && <Alert type="success">{ok}</Alert>}

      <form id="config-form" onSubmit={guardar} className="grid gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-2">
          <div className="mb-4 flex items-center gap-2 text-sm font-bold uppercase tracking-wide text-slate-500">
            <Store size={16} /> Datos de la ferreteria
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Nombre *">
              <input className="input" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} required />
            </Field>
            <Field label="NIT">
              <input className="input" value={form.nit || ''} onChange={(e) => setForm({ ...form, nit: e.target.value })} />
            </Field>
            <Field label="Telefono">
              <input className="input" value={form.telefono || ''} onChange={(e) => setForm({ ...form, telefono: e.target.value })} />
            </Field>
            <Field label="Correo">
              <input type="email" className="input" value={form.correo || ''} onChange={(e) => setForm({ ...form, correo: e.target.value })} />
            </Field>
            <Field label="Direccion" className="sm:col-span-2">
              <input className="input" value={form.direccion || ''} onChange={(e) => setForm({ ...form, direccion: e.target.value })} />
            </Field>
            <Field label="Impuesto por defecto (%)">
              <input
                type="number"
                step="0.01"
                min="0"
                className="input"
                value={form.impuestoPorDefecto}
                onChange={(e) => setForm({ ...form, impuestoPorDefecto: e.target.value })}
              />
            </Field>
            <Field label="Mensaje del comprobante" className="sm:col-span-2">
              <textarea
                className="input"
                rows={2}
                value={form.mensajeComprobante || ''}
                onChange={(e) => setForm({ ...form, mensajeComprobante: e.target.value })}
              />
            </Field>
          </div>
        </div>

        <div className="card h-fit p-5">
          <div className="mb-3 flex items-center gap-2 text-sm font-bold uppercase tracking-wide text-slate-500">
            <Settings size={16} /> Informacion
          </div>
          <p className="text-sm text-slate-500">
            Estos datos se imprimen en el encabezado y pie de los comprobantes de venta en PDF.
          </p>
          <div className="mt-4 rounded-lg bg-slate-50 p-3 text-xs text-slate-500">
            <p className="font-semibold text-slate-700">{form.nombre || 'FerreK27'}</p>
            {form.nit && <p>NIT: {form.nit}</p>}
            {form.direccion && <p>{form.direccion}</p>}
            {form.telefono && <p>Tel: {form.telefono}</p>}
            {form.mensajeComprobante && <p className="mt-2 italic">"{form.mensajeComprobante}"</p>}
          </div>
        </div>
      </form>
    </div>
  );
}
