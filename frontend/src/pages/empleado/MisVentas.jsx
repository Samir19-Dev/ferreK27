import { useCallback, useEffect, useRef, useState } from 'react';
import { Receipt, FileText, Eye, RefreshCw } from 'lucide-react';
import { PageHeader, Modal, Badge, Loading, Alert, EmptyState } from '../../components/ui';
import { ventaService } from '../../services/ventaService';
import { abrirPdf, getErrorMessage } from '../../api/axios';
import { money, number, dateTime, timeOnly } from '../../utils/format';

const REFRESCO_MS = 30000;

export default function MisVentas() {
  const [ventas, setVentas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [detalle, setDetalle] = useState(null);
  const [ultima, setUltima] = useState(null);
  const [refrescando, setRefrescando] = useState(false);
  const solicitud = useRef(0);

  const cargar = useCallback(async ({ silencioso = false } = {}) => {
    const id = ++solicitud.current;
    if (silencioso) setRefrescando(true);
    else setLoading(true);
    try {
      const data = await ventaService.listar();
      if (id !== solicitud.current) return;
      setVentas(data);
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

  useEffect(() => {
    const intervalo = setInterval(() => {
      if (document.visibilityState === 'visible') cargar({ silencioso: true });
    }, REFRESCO_MS);
    const alEnfocar = () => cargar({ silencioso: true });
    window.addEventListener('focus', alEnfocar);
    return () => {
      clearInterval(intervalo);
      window.removeEventListener('focus', alEnfocar);
    };
  }, [cargar]);

  const verComprobante = async (venta) => {
    try {
      await abrirPdf(ventaService.comprobanteUrl(venta.id));
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const completadas = ventas.filter((v) => v.estado === 'COMPLETADA');
  const totalPeriodo = completadas.reduce((acc, v) => acc + Number(v.total || 0), 0);

  return (
    <div>
      <PageHeader
        title="Mis ventas"
        subtitle="Consulta unicamente las ventas que tu registraste."
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-xs text-slate-400">
              Actualizado {ultima ? timeOnly(ultima) : '...'}
            </span>
            <button className="btn-outline" onClick={() => cargar({ silencioso: true })} disabled={refrescando}>
              <RefreshCw size={16} className={refrescando ? 'animate-spin' : ''} /> Actualizar
            </button>
          </div>
        }
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="card mb-4 flex flex-col gap-3 p-6 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Total vendido</p>
          <p className="mt-1 text-4xl font-extrabold tracking-tight text-slate-900">{money(totalPeriodo)}</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Badge color="green">{number(completadas.length)} completadas</Badge>
          <Badge color="slate">{number(ventas.length)} registradas</Badge>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : ventas.length === 0 ? (
          <EmptyState icon={Receipt} text="Aun no has registrado ventas" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Numero</th>
                  <th className="th">Fecha</th>
                  <th className="th">Cliente</th>
                  <th className="th">Pago</th>
                  <th className="th">Estado</th>
                  <th className="th">Total</th>
                  <th className="th text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {ventas.map((v) => (
                  <tr key={v.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="td font-mono text-xs font-semibold">{v.numeroVenta}</td>
                    <td className="td whitespace-nowrap text-xs">{dateTime(v.fechaVenta)}</td>
                    <td className="td">{v.clienteNombre || 'Consumidor final'}</td>
                    <td className="td text-xs">{v.metodoPago}</td>
                    <td className="td">
                      <Badge color={v.estado === 'COMPLETADA' ? 'green' : 'red'}>{v.estado}</Badge>
                    </td>
                    <td className="td whitespace-nowrap text-base font-bold text-slate-900">{money(v.total)}</td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => setDetalle(v)} title="Ver detalle">
                          <Eye size={15} />
                        </button>
                        <button className="btn-ghost btn-sm" onClick={() => verComprobante(v)} title="Comprobante PDF">
                          <FileText size={15} className="text-sky-600" />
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

      <Modal open={Boolean(detalle)} onClose={() => setDetalle(null)} title={`Venta ${detalle?.numeroVenta || ''}`} size="lg">
        {detalle && (
          <div>
            <p className="mb-3 text-sm text-slate-500">
              {dateTime(detalle.fechaVenta)} · {detalle.metodoPago} · {detalle.estado}
            </p>
            <div className="table-wrap rounded-lg border border-slate-200">
              <table className="w-full">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="th">Producto</th>
                    <th className="th">Cant.</th>
                    <th className="th">P. unitario</th>
                    <th className="th">Subtotal</th>
                  </tr>
                </thead>
                <tbody>
                  {detalle.detalles?.map((d) => (
                    <tr key={d.id} className="border-t border-slate-100">
                      <td className="td">{d.productoNombre}</td>
                      <td className="td">{d.cantidad}</td>
                      <td className="td">{money(d.precioUnitario)}</td>
                      <td className="td">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="mt-3 flex items-center justify-end gap-6 text-sm">
              <span className="text-slate-500">Impuesto: {money(detalle.impuesto)}</span>
              <span className="text-lg font-extrabold text-slate-900">Total: {money(detalle.total)}</span>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
