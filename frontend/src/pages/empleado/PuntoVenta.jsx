import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Search,
  ScanBarcode,
  Plus,
  Minus,
  Trash2,
  ShoppingCart,
  Banknote,
  CreditCard,
  ArrowRightLeft,
  Wallet,
  CheckCircle2,
  FileText,
  Package,
} from 'lucide-react';
import { Modal, Badge, Alert, EmptyState, Loading } from '../../components/ui';
import { productoService } from '../../services/catalogoService';
import { ventaService } from '../../services/ventaService';
import { abrirPdf, getErrorMessage } from '../../api/axios';
import { money, number } from '../../utils/format';

const metodos = [
  { value: 'EFECTIVO', label: 'Efectivo', icon: Banknote },
  { value: 'TARJETA', label: 'Tarjeta', icon: CreditCard },
  { value: 'TRANSFERENCIA', label: 'Transferencia', icon: ArrowRightLeft },
  { value: 'MIXTO', label: 'Mixto', icon: Wallet },
];

export default function PuntoVenta() {
  const [productos, setProductos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [texto, setTexto] = useState('');
  const [cart, setCart] = useState([]);
  const [cliente, setCliente] = useState('');
  const [metodoPago, setMetodoPago] = useState('EFECTIVO');
  const [recibido, setRecibido] = useState('');
  const [procesando, setProcesando] = useState(false);
  const [venta, setVenta] = useState(null);
  const searchRef = useRef(null);

  const cargarProductos = () => {
    setLoading(true);
    productoService
      .listar({ estado: true })
      .then(setProductos)
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    cargarProductos();
    searchRef.current?.focus();
  }, []);

  const filtrados = useMemo(() => {
    const term = texto.trim().toLowerCase();
    if (!term) return productos.slice(0, 24);
    return productos
      .filter((p) =>
        [p.nombre, p.codigo, p.codigoBarras, p.marca].filter(Boolean).some((v) => String(v).toLowerCase().includes(term)),
      )
      .slice(0, 60);
  }, [productos, texto]);

  const agregar = (producto) => {
    if (!producto.estado) {
      setError('El producto esta inactivo');
      return;
    }
    if (producto.stock <= 0) {
      setError(`"${producto.nombre}" no tiene stock disponible`);
      return;
    }
    setError('');
    setCart((prev) => {
      const existente = prev.find((i) => i.producto.id === producto.id);
      if (existente) {
        if (existente.cantidad >= producto.stock) {
          setError(`Stock maximo alcanzado para "${producto.nombre}" (${producto.stock})`);
          return prev;
        }
        return prev.map((i) =>
          i.producto.id === producto.id ? { ...i, cantidad: i.cantidad + 1 } : i,
        );
      }
      return [...prev, { producto, cantidad: 1 }];
    });
  };

  const cambiarCantidad = (productoId, delta) => {
    setCart((prev) =>
      prev
        .map((item) => {
          if (item.producto.id !== productoId) return item;
          const nueva = item.cantidad + delta;
          if (nueva > item.producto.stock) {
            setError(`Stock maximo: ${item.producto.stock}`);
            return item;
          }
          return { ...item, cantidad: nueva };
        })
        .filter((item) => item.cantidad > 0),
    );
  };

  const quitar = (productoId) => setCart((prev) => prev.filter((i) => i.producto.id !== productoId));

  const onSearchKeyDown = (event) => {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    const term = texto.trim().toLowerCase();
    if (!term) return;
    const exacto = productos.find(
      (p) => String(p.codigo).toLowerCase() === term || String(p.codigoBarras || '').toLowerCase() === term,
    );
    const objetivo = exacto || filtrados[0];
    if (objetivo) {
      agregar(objetivo);
      setTexto('');
    } else {
      setError('Producto no encontrado');
    }
  };

  const totales = useMemo(() => {
    const subtotal = cart.reduce((acc, i) => acc + Number(i.producto.precioVenta) * i.cantidad, 0);
    const impuesto = cart.reduce(
      (acc, i) =>
        acc + Number(i.producto.precioVenta) * i.cantidad * (Number(i.producto.impuesto || 0) / 100),
      0,
    );
    const total = subtotal + impuesto;
    const pagado = Number(recibido || 0);
    return { subtotal, impuesto, total, cambio: Math.max(0, pagado - total) };
  }, [cart, recibido]);

  const requiereEfectivo = metodoPago === 'EFECTIVO' || metodoPago === 'MIXTO';

  const confirmar = async () => {
    setError('');
    if (cart.length === 0) {
      setError('Agregue productos al carrito');
      return;
    }
    if (requiereEfectivo && Number(recibido || 0) < totales.total) {
      setError('El monto recibido es menor al total');
      return;
    }
    setProcesando(true);
    try {
      const resultado = await ventaService.registrar({
        clienteNombre: cliente || null,
        metodoPago,
        montoRecibido: requiereEfectivo ? Number(recibido || 0) : null,
        items: cart.map((i) => ({ productoId: i.producto.id, cantidad: i.cantidad })),
      });
      setVenta(resultado);
      setCart([]);
      setRecibido('');
      setCliente('');
      setMetodoPago('EFECTIVO');
      cargarProductos();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setProcesando(false);
    }
  };

  const cerrarComprobante = () => {
    setVenta(null);
    setTimeout(() => searchRef.current?.focus(), 100);
  };

  const verComprobante = async (ventaId) => {
    try {
      await abrirPdf(ventaService.comprobanteUrl(ventaId));
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="mb-4 flex flex-col gap-1 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Punto de venta</h1>
          <p className="text-sm text-slate-500">Escanea o busca el producto y registra la venta.</p>
        </div>
        <Badge color="amber">{cart.reduce((a, i) => a + i.cantidad, 0)} articulos en el carrito</Badge>
      </div>

      {error && <Alert type="error">{error}</Alert>}

      <div className="grid gap-4 lg:grid-cols-3">
        <div className="lg:col-span-2">
          <div className="card mb-4 p-4">
            <div className="relative">
              <ScanBarcode size={20} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-brand-600" />
              <input
                ref={searchRef}
                className="input py-3 pl-11 pr-4 text-base"
                value={texto}
                onChange={(e) => setTexto(e.target.value)}
                onKeyDown={onSearchKeyDown}
                placeholder="Escanear codigo de barras o buscar por nombre / codigo"
                autoFocus
              />
            </div>
            <p className="mt-2 text-xs text-slate-400">
              Presiona Enter para agregar el codigo exacto o el primer resultado.
            </p>
          </div>

          <div className="card p-3">
            {loading ? (
              <Loading text="Cargando productos..." />
            ) : filtrados.length === 0 ? (
              <EmptyState icon={Package} text="No se encontraron productos" />
            ) : (
              <div className="grid gap-2 sm:grid-cols-2 xl:grid-cols-3">
                {filtrados.map((p) => {
                  const sinStock = p.stock <= 0;
                  return (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => agregar(p)}
                      disabled={sinStock}
                      className={`flex flex-col rounded-xl border p-3 text-left transition ${
                        sinStock
                          ? 'cursor-not-allowed border-slate-200 bg-slate-50 opacity-60'
                          : 'border-slate-200 bg-white hover:border-brand-400 hover:shadow-md'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <p className="line-clamp-2 text-sm font-semibold text-slate-800">{p.nombre}</p>
                        <Badge color={p.stock === 0 ? 'red' : p.stockBajo ? 'amber' : 'green'}>{p.stock}</Badge>
                      </div>
                      <p className="mt-1 font-mono text-[10px] text-slate-400">{p.codigo}</p>
                      <div className="mt-2 flex items-center justify-between">
                        <span className="text-base font-bold text-slate-900">{money(p.precioVenta)}</span>
                        <span className="rounded-lg bg-brand-100 p-1.5 text-brand-700">
                          <Plus size={16} />
                        </span>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>

        <div className="lg:col-span-1">
          <div className="card flex flex-col lg:sticky lg:top-20">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <div className="flex items-center gap-2 text-sm font-bold text-slate-800">
                <ShoppingCart size={18} /> Carrito
              </div>
              {cart.length > 0 && (
                <button className="text-xs font-semibold text-rose-600 hover:underline" onClick={() => setCart([])}>
                  Vaciar
                </button>
              )}
            </div>

            <div className="max-h-[38vh] flex-1 overflow-y-auto">
              {cart.length === 0 ? (
                <EmptyState icon={ShoppingCart} text="Agrega productos para comenzar" />
              ) : (
                <ul className="divide-y divide-slate-100">
                  {cart.map((item) => (
                    <li key={item.producto.id} className="flex items-start gap-2 px-3 py-3">
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-sm font-semibold text-slate-800">{item.producto.nombre}</p>
                        <p className="text-xs text-slate-400">
                          {money(item.producto.precioVenta)} · stock {item.producto.stock}
                        </p>
                        <div className="mt-2 flex items-center gap-2">
                          <button className="rounded-md border border-slate-300 p-1 hover:bg-slate-50" onClick={() => cambiarCantidad(item.producto.id, -1)}>
                            <Minus size={14} />
                          </button>
                          <span className="w-8 text-center text-sm font-bold">{item.cantidad}</span>
                          <button className="rounded-md border border-slate-300 p-1 hover:bg-slate-50" onClick={() => cambiarCantidad(item.producto.id, 1)}>
                            <Plus size={14} />
                          </button>
                        </div>
                      </div>
                      <div className="flex flex-col items-end gap-1">
                        <span className="text-sm font-bold text-slate-900">
                          {money(Number(item.producto.precioVenta) * item.cantidad)}
                        </span>
                        <button className="text-rose-500 hover:text-rose-700" onClick={() => quitar(item.producto.id)}>
                          <Trash2 size={15} />
                        </button>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="space-y-3 border-t border-slate-200 p-4">
              <div>
                <label className="label">Cliente (opcional)</label>
                <input className="input" value={cliente} onChange={(e) => setCliente(e.target.value)} placeholder="Consumidor final" />
              </div>

              <div>
                <label className="label">Metodo de pago</label>
                <div className="grid grid-cols-2 gap-2">
                  {metodos.map((m) => {
                    const Icon = m.icon;
                    return (
                      <button
                        key={m.value}
                        type="button"
                        onClick={() => setMetodoPago(m.value)}
                        className={`flex items-center justify-center gap-1.5 rounded-lg border px-2 py-2 text-xs font-semibold transition ${
                          metodoPago === m.value
                            ? 'border-brand-500 bg-brand-50 text-brand-800'
                            : 'border-slate-300 bg-white text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        <Icon size={15} /> {m.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {requiereEfectivo && (
                <div>
                  <label className="label">Monto recibido</label>
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    className="input text-lg font-bold"
                    value={recibido}
                    onChange={(e) => setRecibido(e.target.value)}
                    placeholder="0"
                  />
                  <div className="mt-1 flex items-center justify-between text-sm">
                    <span className="text-slate-500">Cambio</span>
                    <span className="font-bold text-emerald-600">{money(totales.cambio)}</span>
                  </div>
                </div>
              )}

              <div className="space-y-1 border-t border-dashed border-slate-200 pt-2 text-sm">
                <div className="flex justify-between">
                  <span className="text-slate-500">Subtotal</span>
                  <span>{money(totales.subtotal)}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-slate-500">Impuesto</span>
                  <span>{money(totales.impuesto)}</span>
                </div>
                <div className="flex items-center justify-between border-t border-slate-200 pt-2">
                  <span className="text-base font-bold text-slate-900">Total</span>
                  <span className="text-xl font-extrabold text-slate-900">{money(totales.total)}</span>
                </div>
              </div>

              <button className="btn-primary w-full py-3 text-base" onClick={confirmar} disabled={procesando || cart.length === 0}>
                <CheckCircle2 size={20} />
                {procesando ? 'Procesando...' : 'Confirmar venta'}
              </button>
            </div>
          </div>
        </div>
      </div>

      <Modal
        open={Boolean(venta)}
        onClose={cerrarComprobante}
        title="Venta registrada"
        size="sm"
        footer={
          <div className="flex flex-col gap-2 sm:flex-row sm:justify-end">
            <button className="btn-outline" onClick={() => venta && verComprobante(venta.id)}>
              <FileText size={16} /> Comprobante PDF
            </button>
            <button className="btn-primary" onClick={cerrarComprobante}>
              Nueva venta
            </button>
          </div>
        }
      >
        {venta && (
          <div className="text-center">
            <div className="mx-auto mb-3 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-100 text-emerald-600">
              <CheckCircle2 size={30} />
            </div>
            <p className="text-lg font-bold text-slate-900">Venta {venta.numeroVenta}</p>
            <p className="text-sm text-slate-500">Registrada correctamente</p>
            <div className="mt-4 space-y-2 rounded-xl bg-slate-50 p-4 text-left text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Total</span>
                <span className="font-bold">{money(venta.total)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Metodo</span>
                <span>{venta.metodoPago}</span>
              </div>
              {venta.montoRecibido != null && (
                <>
                  <div className="flex justify-between">
                    <span className="text-slate-500">Recibido</span>
                    <span>{money(venta.montoRecibido)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-500">Cambio</span>
                    <span className="font-bold text-emerald-600">{money(venta.cambio)}</span>
                  </div>
                </>
              )}
              <div className="flex justify-between">
                <span className="text-slate-500">Articulos</span>
                <span>{number(venta.detalles?.reduce((a, d) => a + d.cantidad, 0))}</span>
              </div>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
