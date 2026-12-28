import { useEffect, useMemo, useState } from 'react';
import { Boxes, PackageSearch, AlertTriangle, PackageX } from 'lucide-react';
import { PageHeader, SearchInput, Badge, Loading, Alert, EmptyState, StatCard } from '../../components/ui';
import { productoService } from '../../services/catalogoService';
import { getErrorMessage } from '../../api/axios';
import { money, number } from '../../utils/format';

export default function ConsultaStock() {
  const [texto, setTexto] = useState('');
  const [productos, setProductos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let activo = true;
    setLoading(true);
    const timer = setTimeout(() => {
      productoService
        .listar({ texto: texto.trim() || undefined })
        .then((data) => {
          if (activo) setProductos(data);
        })
        .catch((err) => {
          if (activo) setError(getErrorMessage(err));
        })
        .finally(() => {
          if (activo) setLoading(false);
        });
    }, 300);

    return () => {
      activo = false;
      clearTimeout(timer);
    };
  }, [texto]);

  const resumen = useMemo(() => {
    const agotados = productos.filter((p) => Number(p.stock) <= 0).length;
    const bajos = productos.filter((p) => Number(p.stock) > 0 && p.stockBajo).length;
    return { total: productos.length, agotados, bajos };
  }, [productos]);

  return (
    <div>
      <PageHeader
        title="Consulta de stock"
        subtitle="Verifica la disponibilidad de productos antes de vender."
      />

      {error && <Alert type="error">{error}</Alert>}

      <div className="mb-5 grid gap-4 sm:grid-cols-3">
        <StatCard title="Productos encontrados" value={number(resumen.total)} icon={Boxes} />
        <StatCard title="Stock bajo" value={number(resumen.bajos)} icon={AlertTriangle} tone="red" />
        <StatCard title="Agotados" value={number(resumen.agotados)} icon={PackageX} tone="violet" />
      </div>

      <div className="card overflow-hidden">
        <div className="border-b border-slate-200 p-4">
          <SearchInput
            value={texto}
            onChange={setTexto}
            placeholder="Buscar por nombre, codigo, codigo de barras o marca..."
            className="max-w-xl"
          />
        </div>

        {loading ? (
          <Loading text="Consultando inventario..." />
        ) : productos.length === 0 ? (
          <EmptyState icon={PackageSearch} text="No se encontraron productos con ese criterio" />
        ) : (
          <div className="table-wrap">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Codigo</th>
                  <th className="th">Producto</th>
                  <th className="th">Categoria</th>
                  <th className="th">Unidad</th>
                  <th className="th text-right">Precio</th>
                  <th className="th text-right">Stock</th>
                  <th className="th">Disponibilidad</th>
                </tr>
              </thead>
              <tbody>
                {productos.map((p) => {
                  const stock = Number(p.stock ?? 0);
                  const agotado = stock <= 0;
                  return (
                    <tr key={p.id} className="border-t border-slate-100 hover:bg-slate-50/60">
                      <td className="td font-mono text-xs">{p.codigo}</td>
                      <td className="td">
                        <p className="font-medium text-slate-800">{p.nombre}</p>
                        {p.marca && <p className="text-xs text-slate-400">{p.marca}</p>}
                      </td>
                      <td className="td text-xs">{p.categoriaNombre || '-'}</td>
                      <td className="td text-xs">{p.unidadMedida}</td>
                      <td className="td text-right font-semibold">{money(p.precioVenta)}</td>
                      <td className="td text-right font-mono">{number(stock)}</td>
                      <td className="td">
                        {agotado ? (
                          <Badge color="red">Agotado</Badge>
                        ) : p.stockBajo ? (
                          <Badge color="amber">Stock bajo</Badge>
                        ) : (
                          <Badge color="green">Disponible</Badge>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
