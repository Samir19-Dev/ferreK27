import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import { HomeRedirect, ProtectedRoute } from './components/ProtectedRoute';
import Login from './pages/Login';
import CambiarContrasena from './pages/CambiarContrasena';
import Dashboard from './pages/admin/Dashboard';
import Productos from './pages/admin/Productos';
import Categorias from './pages/admin/Categorias';
import Proveedores from './pages/admin/Proveedores';
import Compras from './pages/admin/Compras';
import Inventario from './pages/admin/Inventario';
import Kardex from './pages/admin/Kardex';
import Empleados from './pages/admin/Empleados';
import Ventas from './pages/admin/Ventas';
import Devoluciones from './pages/admin/Devoluciones';
import Reportes from './pages/admin/Reportes';
import Configuracion from './pages/admin/Configuracion';
import PuntoVenta from './pages/empleado/PuntoVenta';
import MisVentas from './pages/empleado/MisVentas';
import ConsultaStock from './pages/empleado/ConsultaStock';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/cambiar-contrasena" element={<CambiarContrasena />} />
      <Route path="/" element={<HomeRedirect />} />

      <Route
        element={
          <ProtectedRoute role="ADMIN">
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="/admin" element={<Dashboard />} />
        <Route path="/admin/productos" element={<Productos />} />
        <Route path="/admin/categorias" element={<Categorias />} />
        <Route path="/admin/proveedores" element={<Proveedores />} />
        <Route path="/admin/compras" element={<Compras />} />
        <Route path="/admin/inventario" element={<Inventario />} />
        <Route path="/admin/kardex" element={<Kardex />} />
        <Route path="/admin/empleados" element={<Empleados />} />
        <Route path="/admin/ventas" element={<Ventas />} />
        <Route path="/admin/devoluciones" element={<Devoluciones />} />
        <Route path="/admin/reportes" element={<Reportes />} />
        <Route path="/admin/configuracion" element={<Configuracion />} />
      </Route>

      <Route
        element={
          <ProtectedRoute role="EMPLEADO">
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="/pos" element={<PuntoVenta />} />
        <Route path="/mis-ventas" element={<MisVentas />} />
        <Route path="/stock" element={<ConsultaStock />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
