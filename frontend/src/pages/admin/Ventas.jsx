import { useCallback, useEffect, useRef, useState } from 'react';
import { Eye, FileText, Ban, Receipt, Filter, RefreshCw, TrendingUp } from 'lucide-react';
import { PageHeader, Modal, Field, Badge, Loading, Alert, EmptyState, StatCard } from '../../components/ui';
import { ventaService } from '../../services/ventaService';
import { abrirPdf, getErrorMessage } from '../../api/axios';
import {
  money,
  number,
  date,
  dateTime,
  timeOnly,
  startOfDayIso,
  endOfDayIso,
  daysAgoInput,
  todayInput,
} from '../../utils/format';

const REFRESCO_MS = 30000;

export default function Ventas() {
  const [ventas, setVentas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [desde, setDesde] = useState(daysAgoInput(30));
  const [hasta, setHasta] = useState(todayInput());
  const [detalle, setDetalle] = useState(null);
  const [anular, setAnular] = useState(null);
  const [motivo, setMotivo] = useState('');
  const [procesando, setProcesando] = useState(false);
  const [ultima, setUltima] = useState(null);
  const [refrescando, setRefrescando] = useState(false);
  const solicitud = useRef(0);

  const cargar = useCallback(
    async ({ silencioso = false } = {}) => {
      const id = ++solicitud.current;
      if (silencioso) setRefrescando(true);
      else setLoading(true);
      setError('');
      try {
        const data = await ventaService.listar({
          desde: startOfDayIso(desde),
          hasta: endOfDayIso(hasta),
        });
        if (id !== solicitud.current) return;
        setVentas(data);
        setUltima(new Date());
      } catch (err) {
        if (id === solicitud.current) setError(getErrorMessage(err));
      } finally {
        if (id === solicitud.current) {
          setLoading(false);
          setRefrescando(false);
        }
      }
    },
    [desde, hasta],
  );

  useEffect(() => {
    cargar();
  }, [cargar]);

  // Las ventas nuevas aparecen sin recargar la pagina.
  useEffect(() => {
    const intervalo = setInterval(() => {
      if (document.visibilityState === 'visible') cargar({ silencioso: true });
    }, REFRESCO_MS);
    const alEnfocar = () => cargar({ silencioso: true });
    const alCambiarVisibilidad = () => {
      if (document.visibilityState === 'visible') cargar({ silencioso: true });
    };
    window.addEventListener('focus', alEnfocar);
    document.addEventListener('visibilitychange', alCambiarVisibilidad);
    return () => {
      clearInterval(intervalo);
      window.removeEventListener('focus', alEnfocar);
      document.removeEventListener('visibilitychange', alCambiarVisibilidad);
    };
  }, [cargar]);

  const verComprobante = async (venta) => {
    try {
      await abrirPdf(ventaService.comprobanteUrl(venta.id));
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const confirmarAnulacion = async () => {
    if (!anular) return;
    setProcesando(true);
    try {
      await ventaService.anular(anular.id, motivo || 'Anulacion administrativa');
      setAnular(null);
      setMotivo('');
      await cargar({ silencioso: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setProcesando(false);
    }
  };

  const completadas = ventas.filter((v) => v.estado === 'COMPLETADA');
  const totalRango = completadas.reduce((acc, v) => acc + Number(v.total || 0), 0);
  const ticketPromedio = completadas.length > 0 ? totalRango / completadas.length : 0;

  return (
    <div>
      <PageHeader
        title="Ventas"
        subtitle="Consulta, comprobantes y anulacion de ventas."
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

      <div className="mb-4 grid gap-4 sm:grid-cols-3">
        <div className="card flex flex-col justify-between p-5">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Total vendido</p>
          <p className="mt-2 text-3xl font-extrabold tracking-tight text-slate-900">{money(totalRango)}</p>
          <p className="mt-1 text-xs text-slate-400">
            {number(completadas.length)} completadas · {number(ventas.length - completadas.length)} anuladas
          </p>
        </div>
        <StatCard
          title="Ventas en el rango"
          value={number(ventas.length)}
          icon={Receipt}
          tone="blue"
          hint={`${date(desde)} al ${date(hasta)}`}
        />
        <StatCard
          title="Ticket promedio"
          value={money(ticketPromedio)}
          icon={TrendingUp}
          tone="green"
          hint="Solo ventas completadas"
        />
      </div>

      <div className="card mb-4 flex flex-col gap-3 p-4 sm:flex-row sm:items-end">
        <div>
          <label className="label">Desde</label>
          <input type="date" className="input" value={desde} onChange={(e) => setDesde(e.target.value)} />
        </div>
        <div>
          <label className="label">Hasta</label>
          <input type="date" className="input" value={hasta} onChange={(e) => setHasta(e.target.value)} />
        </div>
        <button className="btn-dark sm:ml-auto" onClick={() => cargar()}>
          <Filter size={16} /> Filtrar
        </button>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <Loading />
        ) : ventas.length === 0 ? (
          <EmptyState icon={Receipt} text="No hay ventas en el rango seleccionado" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Numero</th>
                  <th className="th">Fecha</th>
                  <th className="th">Cliente</th>
                  <th className="th">Empleado</th>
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
                    <td className="td text-slate-500">{v.usuarioNombre}</td>
                    <td className="td text-xs">{v.metodoPago}</td>
                    <td className="td">
                      <Badge color={v.estado === 'COMPLETADA' ? 'green' : 'red'}>{v.estado}</Badge>
                    </td>
                    <td className="td font-semibold">{money(v.total)}</td>
                    <td className="td">
                      <div className="flex justify-end gap-1">
                        <button className="btn-ghost btn-sm" onClick={() => setDetalle(v)} title="Ver detalle">
                          <Eye size={15} />
                        </button>
                        <button className="btn-ghost btn-sm" onClick={() => verComprobante(v)} title="Comprobante PDF">
                          <FileText size={15} className="text-sky-600" />
                        </button>
                        {v.estado === 'COMPLETADA' && (
                          <button className="btn-ghost btn-sm" onClick={() => setAnular(v)} title="Anular venta">
                            <Ban size={15} className="text-rose-600" />
                          </button>
                        )}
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
        open={Boolean(detalle)}
        onClose={() => setDetalle(null)}
        title={`Venta ${detalle?.numeroVenta || ''}`}
        size="lg"
        footer={
          detalle && (
            <div className="flex justify-end gap-2">
              <button className="btn-outline" onClick={() => verComprobante(detalle)}>
                <FileText size={16} /> Comprobante PDF
              </button>
              <button className="btn-dark" onClick={() => setDetalle(null)}>
                Cerrar
              </button>
            </div>
          )
        }
      >
        {detalle && (
          <div>
            <div className="mb-3 grid gap-1 text-sm text-slate-600 sm:grid-cols-2">
              <p>
                <span className="text-slate-400">Fecha: </span>
                {dateTime(detalle.fechaVenta)}
              </p>
              <p>
                <span className="text-slate-400">Empleado: </span>
                {detalle.usuarioNombre}
              </p>
              <p>
                <span className="text-slate-400">Cliente: </span>
                {detalle.clienteNombre || 'Consumidor final'}
              </p>
              <p>
                <span className="text-slate-400">Metodo: </span>
                {detalle.metodoPago}
              </p>
              <p>
                <span className="text-slate-400">Estado: </span>
                <Badge color={detalle.estado === 'COMPLETADA' ? 'green' : 'red'}>{detalle.estado}</Badge>
              </p>
            </div>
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
                      <td className="td">
                        <p className="font-medium">{d.productoNombre}</p>
                        <p className="font-mono text-[10px] text-slate-400">{d.productoCodigo}</p>
                      </td>
                      <td className="td">{d.cantidad}</td>
                      <td className="td">{money(d.precioUnitario)}</td>
                      <td className="td">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="mt-3 space-y-1 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Subtotal</span>
                <span>{money(detalle.subtotal)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Impuesto</span>
                <span>{money(detalle.impuesto)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Descuento</span>
                <span>- {money(detalle.descuento)}</span>
              </div>
              <div className="flex justify-between border-t border-slate-200 pt-1 text-base font-bold">
                <span>Total</span>
                <span>{money(detalle.total)}</span>
              </div>
              {detalle.montoRecibido != null && (
                <>
                  <div className="flex justify-between">
                    <span className="text-slate-500">Recibido</span>
                    <span>{money(detalle.montoRecibido)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-500">Cambio</span>
                    <span>{money(detalle.cambio)}</span>
                  </div>
                </>
              )}
            </div>
          </div>
        )}
      </Modal>

      <Modal
        open={Boolean(anular)}
        onClose={() => setAnular(null)}
        title="Anular venta"
        size="sm"
        footer={
          <div className="flex justify-end gap-2">
            <button className="btn-outline" onClick={() => setAnular(null)}>
              Cancelar
            </button>
            <button className="btn-danger" onClick={confirmarAnulacion} disabled={procesando}>
              {procesando ? 'Anulando...' : 'Anular venta'}
            </button>
          </div>
        }
      >
        {anular && (
          <div className="space-y-3">
            <Alert type="warning">
              Se anulara la venta {anular.numeroVenta} por {money(anular.total)} y el stock sera devuelto al inventario.
            </Alert>
            <Field label="Motivo *">
              <textarea
                className="input"
                rows={3}
                value={motivo}
                onChange={(e) => setMotivo(e.target.value)}
                placeholder="Motivo de la anulacion"
              />
            </Field>
          </div>
        )}
      </Modal>
    </div>
  );
}
