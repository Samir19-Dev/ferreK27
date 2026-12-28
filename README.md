# FerreK27

[![Java 17](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Spring Boot 3.5](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React 18](https://img.shields.io/badge/React-18-20232A?style=flat-square&logo=react&logoColor=61DAFB)](https://react.dev/)
[![Vite 7](https://img.shields.io/badge/Vite-7-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vite.dev/)
[![MySQL 8](https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Docker Compose](https://img.shields.io/badge/Docker_Compose-2496ED?style=flat-square&logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![JWT](https://img.shields.io/badge/Auth-JWT_%2B_refresh_rotativo-000000?style=flat-square&logo=jsonwebtokens&logoColor=white)](#seguridad)
[![Pruebas](https://img.shields.io/badge/Pruebas-19_JUnit_5-25A162?style=flat-square&logo=junit5&logoColor=white)](#pruebas)

Sistema web de **inventario y punto de venta para ferreteria** pensado para operar un negocio real: punto de venta agil, control de stock por kardex, compras, devoluciones, reportes exportables y seguridad por roles. Todo el stack se levanta en local con un solo comando usando Docker Compose.

- **Backend:** API REST con Java 17 + Spring Boot 3.5, Spring Security + JWT (access token corto y refresh rotativo en cookie `HttpOnly`), JPA/Hibernate, Flyway y MySQL 8.
- **Frontend:** SPA con React 18 + Vite 7, React Router 7, Axios y Tailwind CSS.
- **Infraestructura:** Docker + Docker Compose para base de datos, backend y frontend, con HTTPS opcional y respaldos automatizados.

| Demo local | Documentacion |
|---|---|
| [Como ejecutarlo](#demo-local-con-docker) | [API REST](#api-rest) · [Base de datos](#base-de-datos) · [Seguridad](#seguridad) |

---

## Capturas

| Login | Dashboard |
|---|---|
| ![Pantalla de inicio de sesion](docs/screenshots/login.png) | ![Dashboard con ventas, ganancias y alertas de stock](docs/screenshots/dashboard.png) |

| Punto de venta (empleado) | Reportes (admin) |
|---|---|
| ![Punto de venta con carrito y calculo de cambio](docs/screenshots/punto-venta.png) | ![Reportes con indicadores de ventas, ganancias e inventario](docs/screenshots/reportes.png) |

> Capturas tomadas de la aplicacion local con datos de demostracion.

---

## Aspectos destacados

- **Punto de venta completo:** busqueda por codigo, codigo de barras o nombre, carrito con control de stock, cuatro metodos de pago (efectivo, tarjeta, transferencia y mixto), calculo de cambio y comprobante en PDF.
- **Inventario confiable:** el stock solo cambia con movimientos registrados (ventas, compras, devoluciones y ajustes) y cada producto tiene su kardex; se bloquean ventas sin stock y ediciones que intenten alterar existencias por fuera del kardex.
- **Seguridad por diseno:** JWT de corta duracion, refresh rotativo con deteccion de reuso, bloqueo por intentos fallidos, cambio de contrasena obligatorio en el primer acceso, autorizacion por `@PreAuthorize` y auditoria de acciones criticas.
- **Reportes y exportacion:** ventas por dia, mes y empleado, productos mas vendidos, inventario, stock bajo, ganancias y compras, exportables a CSV, Excel y PDF.
- **Listo para contenedores:** `docker compose up -d --build` levanta MySQL, backend y frontend; incluye healthchecks, backend sin privilegios con sistema de archivos de solo lectura, HTTPS con Nginx y scripts de respaldo.
- **Calidad:** 19 pruebas automatizadas (JUnit 5, Mockito e integracion con MockMvc) cubriendo seguridad, ventas, productos, reportes y sesiones.

---

## Caracteristicas

### Administrador
- Dashboard con ventas, ganancias, productos mas vendidos y alertas de stock.
- Gestion de productos, categorias, proveedores y empleados.
- Registro de compras con entrada automatica de inventario.
- Ajustes de inventario y kardex por producto.
- Consulta, anulacion de ventas y comprobantes en PDF.
- Registro de devoluciones con reintegro de stock.
- Reportes de ventas, inventario, ganancias, compras y empleados.
- Exportacion de reportes en **CSV, Excel y PDF**.
- Configuracion de los datos de la ferreteria.

### Empleado
- Inicio de sesion.
- Punto de venta con busqueda por codigo, codigo de barras o nombre.
- Carrito, control de stock, metodos de pago y calculo de cambio.
- Comprobante de venta en PDF.
- Consulta de stock y disponibilidad de productos.
- Consulta unicamente de sus propias ventas.

> La seguridad se valida en el backend con JWT y roles. El frontend solo oculta opciones, no es la fuente de autorizacion.

---

## Tecnologias

| Parte | Tecnologia |
|---|---|
| Backend | Java 17, Spring Boot 3.5 |
| Seguridad | Spring Security, JWT corto (jjwt), refresh rotativo en cookie HttpOnly, BCrypt |
| Persistencia | Spring Data JPA, Hibernate, MySQL 8, Flyway |
| Validaciones | Bean Validation |
| Documentacion | Springdoc OpenAPI / Swagger UI |
| PDF / Excel | OpenPDF, Apache POI |
| Frontend | React 18, Vite 7, React Router 7, Axios, Tailwind CSS |
| Contenedores | Docker, Docker Compose |
| Pruebas | JUnit 5, Mockito |

---

## Arquitectura

```mermaid
flowchart LR
    U[Usuario<br/>ADMIN o EMPLEADO] -->|HTTP / HTTPS| N[Nginx<br/>SPA React 18 + Vite]
    N -->|proxy /api| B[Spring Boot 3.5<br/>API REST + Spring Security]
    B -->|JPA / Hibernate| M[(MySQL 8<br/>migraciones Flyway)]
    B --> E[Comprobantes PDF<br/>Reportes CSV, Excel y PDF]
```

| Capa | Responsabilidad |
|---|---|
| **Frontend (`frontend/`)** | SPA con rutas protegidas por rol, contexto de autenticacion, interceptor Axios que renueva el access token y reintenta la peticion, graficas con Recharts y vistas de administracion y punto de venta. |
| **Backend (`backend/`)** | API REST organizada por dominio (`auth`, `producto`, `venta`, `inventario`, `reporte`, ...). Controladores delgados, servicios transaccionales, repositorios Spring Data y mapeo a DTO. |
| **Seguridad** | Filtro JWT, `@PreAuthorize` por endpoint, BCrypt para contrasenas, refresh tokens hasheados en base de datos y cookie `HttpOnly` + `SameSite=Strict`. |
| **Datos** | MySQL 8 con migraciones versionadas con Flyway (`V1`–`V5`), llaves foraneas, indices y restricciones de unicidad. |
| **Infraestructura** | Docker Compose con healthchecks, Nginx como proxy inverso y servidor de estaticos, override HTTPS con TLS/HSTS, pruebas de humo y respaldo de la base de datos. |

---

## Estructura

```text
ferreK27/
├── backend/
│   ├── src/main/java/com/ferrek27/
│   │   ├── auth/            # login, perfil, logout
│   │   ├── auditoria/       # registro de acciones criticas
│   │   ├── categoria/
│   │   ├── compra/
│   │   ├── config/          # seguridad, OpenAPI, datos iniciales
│   │   ├── configuracion/   # datos de la ferreteria
│   │   ├── devolucion/
│   │   ├── exception/       # manejo global de errores
│   │   ├── inventario/      # movimientos, ajustes y kardex
│   │   ├── producto/
│   │   ├── proveedor/
│   │   ├── reporte/         # reportes y exportaciones
│   │   ├── security/        # JWT, filtros, UserDetails
│   │   ├── user/
│   │   └── venta/
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/    # V1 a V5 (Flyway)
│   ├── src/test/            # pruebas JUnit 5 + Mockito + integracion
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/             # cliente Axios, refresh y reintento
│   │   ├── components/      # layout, UI reutilizable, rutas protegidas
│   │   ├── context/         # autenticacion y renovacion de sesion
│   │   ├── hooks/
│   │   ├── pages/           # admin y empleado
│   │   ├── services/        # consumo de la API
│   │   └── utils/
│   ├── Dockerfile
│   ├── nginx.conf           # HTTP local
│   ├── nginx-https.conf     # TLS + HSTS (produccion)
│   └── package.json
├── docs/
│   ├── AUDITORIA_SEGURIDAD_2026-11-23.md
│   └── screenshots/          # capturas para el README
├── scripts/
│   ├── backup-mysql.ps1
│   └── generate-self-signed-cert.ps1
├── docker-compose.yml
├── docker-compose.https.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## Requisitos

- Docker Desktop con Docker Compose **o**
- Java 17+, Maven 3.9+, Node.js 20+ y MySQL 8.

---

## Demo local con Docker

No hay una demo publica desplegada: el proyecto se ejecuta completo en tu equipo con Docker Compose (las [capturas](#capturas) muestran la aplicacion en funcionamiento con datos de demostracion).

1. Clonar el repositorio y copiar las variables de entorno:

   ```bash
   git clone https://github.com/Samir19-Dev/ferreK27.git
   cd ferreK27
   cp .env.example .env
   ```

   Editar `.env` y cambiar `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `JWT_SECRET` y `ADMIN_PASSWORD`.
   Opcionales: `JWT_EXPIRATION` (15 min por defecto), `REFRESH_EXPIRATION_DAYS` (7),
   `REFRESH_COOKIE_SECURE` (`true` con HTTPS), `APP_CORS_ALLOWED_ORIGINS` y
   `APP_ZONA_HORARIA` (`America/Bogota` por defecto).

2. Levantar los servicios:

   ```bash
   docker compose up -d --build
   ```

3. Esperar a que el backend termine las migraciones (el primer arranque tarda mas).

4. Abrir:

   - Frontend: <http://localhost:5173>
   - API: <http://localhost:8080>
   - Swagger UI (solo si `SWAGGER_ENABLED=true`): <http://localhost:8080/swagger-ui.html>

5. Iniciar sesion con el usuario administrador inicial:

   ```text
   Usuario:    admin
   Contrasena: Admin123*
   Correo:     admin@ferrek27.com
   ```

   Los valores se pueden cambiar desde `.env` antes del primer arranque.
   En una instalacion nueva el sistema pedira cambiar la contrasena inicial al
   entrar (`FORZAR_CAMBIO_INICIAL=true`). Los usuarios creados desde
   administracion y aquellos cuya contrasena se restablece tambien deben
   cambiarla en su siguiente acceso. La nueva contrasena debe cumplir la
   politica (minimo 10 caracteres, mayuscula, minuscula, numero y simbolo).
   Tambien puedes cambiarla en cualquier momento desde **Cambiar contrasena**
   en el menu lateral.

Para detener:

```bash
docker compose down
```

Para eliminar tambien los datos de MySQL:

```bash
docker compose down -v
```

---

## Desarrollo local (sin contenedores)

### 1. Base de datos

```bash
docker run -d --name ferrek27-mysql \
  -e MYSQL_DATABASE=ferrek27 \
  -e MYSQL_USER=ferrek27_user \
  -e MYSQL_PASSWORD=ferrek27_pass \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3307:3306 mysql:8
```

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

Variables opcionales: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, `ADMIN_*`, `APP_ZONA_HORARIA`.

Las fechas-hora se almacenan en **UTC** y se agrupan/muestran en `APP_ZONA_HORARIA`,
por lo que las ventas de la noche caen en el dia real del negocio. Mantener el
backend en UTC (el `docker-compose.yml` fija `TZ: UTC`).

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Vite sirve en <http://localhost:5173> y redirige `/api` a `http://localhost:8080`.

---

## Usuarios y roles

| Rol | Acceso |
|---|---|
| `ADMIN` | Todo el sistema: usuarios, productos, categorias, proveedores, compras, inventario, ventas, devoluciones, reportes y configuracion. |
| `EMPLEADO` | Punto de venta, consulta de productos/stock, registro de ventas y consulta de sus propias ventas. |

El administrador puede crear empleados desde **Empleados**. Un usuario desactivado no puede iniciar sesion, pero sus ventas se conservan.

---

## API REST

Base: `/api`. Todos los endpoints salvo el login requieren `Authorization: Bearer <token>`.

### Autenticacion
```http
POST /api/auth/login             # devuelve access token y cookie de refresh
POST /api/auth/refresh           # rota el refresh token (cookie HttpOnly)
POST /api/auth/logout            # revoca la sesion y borra la cookie
POST /api/auth/cambiar-contrasena # cambia la clave del usuario autenticado
GET  /api/auth/perfil
```

### Productos
```http
GET    /api/productos?texto=&categoriaId=&estado=&stockBajo=
GET    /api/productos/{id}
GET    /api/productos/buscar?texto=
GET    /api/productos/stock-bajo
GET    /api/productos/agotados
POST   /api/productos            (ADMIN)
PUT    /api/productos/{id}       (ADMIN)
PATCH  /api/productos/{id}/estado?estado=true|false (ADMIN)
DELETE /api/productos/{id}       (ADMIN)
```

### Categorias y proveedores
```http
GET/POST/PUT/DELETE /api/categorias
GET/POST/PUT/DELETE /api/proveedores
PATCH /api/categorias/{id}/estado
PATCH /api/proveedores/{id}/estado
```

### Inventario
```http
GET  /api/inventario/movimientos?productoId=
POST /api/inventario/ajuste
GET  /api/inventario/kardex/{productoId}
```

### Compras
```http
GET  /api/compras
POST /api/compras
```

### Ventas y devoluciones
```http
POST /api/ventas
GET  /api/ventas?desde=&hasta=
GET  /api/ventas/{id}
POST /api/ventas/{id}/anular
GET  /api/ventas/{id}/comprobante      (PDF)
GET  /api/devoluciones
POST /api/devoluciones
```

### Usuarios
```http
GET    /api/usuarios?rol=EMPLEADO
GET    /api/usuarios/{id}
POST   /api/usuarios
PUT    /api/usuarios/{id}
PATCH  /api/usuarios/{id}/estado?estado=true|false
DELETE /api/usuarios/{id}
```

### Reportes (ADMIN)
```http
GET /api/reportes/resumen?desde=&hasta=
GET /api/reportes/ventas-por-dia?desde=&hasta=
GET /api/reportes/ventas-por-mes?desde=&hasta=   # sin rango: ultimos 12 meses
GET /api/reportes/productos-mas-vendidos
GET /api/reportes/inventario
GET /api/reportes/stock-bajo
GET /api/reportes/ventas-por-empleado?desde=&hasta=
GET /api/reportes/ganancias?desde=&hasta=
GET /api/reportes/compras-por-proveedor
GET /api/reportes/export?reporte=ventas&formato=csv|pdf|xlsx&desde=&hasta=
```

### Configuracion
```http
GET /api/configuracion
PUT /api/configuracion
```

La documentacion interactiva completa esta disponible en **Swagger UI** solo si
se arranca con `SWAGGER_ENABLED=true` (por defecto esta deshabilitada, tambien
en Docker Compose). En produccion debe permanecer deshabilitada.

---

## Base de datos

Flyway crea y actualiza el esquema automaticamente al arrancar el backend con las migraciones:

```text
backend/src/main/resources/db/migration/V1__init.sql
backend/src/main/resources/db/migration/V2__sesion_segura.sql
backend/src/main/resources/db/migration/V3__control_intentos_login.sql
backend/src/main/resources/db/migration/V4__refresh_tokens.sql
```

Tablas principales: `usuarios`, `categorias`, `proveedores`, `productos`, `ventas`, `detalle_venta`, `compras`, `detalle_compra`, `movimientos_inventario`, `devoluciones`, `detalle_devolucion`, `auditoria`, `refresh_tokens` y `configuracion`.

Incluye llaves foraneas, indices y restricciones de unicidad (codigo interno, codigo de barras, usuario, correo, NIT).

---

## Pruebas

```bash
cd backend
mvn test
```

Se incluyen **19 pruebas** con JUnit 5 y Mockito: creacion de usuarios y politica
de contrasenas, mapeo de productos, bloqueo de cuentas, proteccion del ultimo
administrador, Swagger deshabilitado, CSV seguro, stock por kardex, refresh
rotativo con deteccion de reuso, logout, cambio de contrasena obligatorio con
revocacion de sesiones y nombre de archivo de reportes.

---

## Flujo de venta

1. El empleado busca o escanea el producto.
2. Se valida el stock y se agrega al carrito.
3. Se selecciona el metodo de pago (efectivo, tarjeta, transferencia o mixto).
4. Si es efectivo/mixto se calcula el cambio.
5. Al confirmar:
   - se valida el stock,
   - se descuenta el inventario,
   - se guarda la venta y su detalle,
   - se registra el movimiento de inventario y la auditoria,
   - se genera el comprobante PDF.

---

## Seguridad

- Contrasenas cifradas con `BCryptPasswordEncoder`.
- Access token JWT de **15 minutos** con rol `ADMIN` o `EMPLEADO` y version de sesion.
- Refresh token rotativo de 7 dias en cookie `HttpOnly`, `SameSite=Strict`, `Path=/api/auth`; solo se guarda su hash SHA-256.
- El reuso de un refresh token revocado invalida toda la familia; logout, cambio de contrasena y desactivacion revocan las sesiones.
- Politica de contrasenas: minimo 10 caracteres con mayuscula, minuscula, numero y simbolo; maximo 72 bytes (limite de BCrypt).
- Cambio de contrasena obligatorio en el primer acceso para el administrador inicial y para las cuentas creadas o restablecidas por un administrador; el resto de la API queda bloqueado (`403`) hasta completarlo.
- El cambio de contrasena exige la clave actual, revoca las sesiones previas y emite tokens nuevos; la pagina **Cambiar contrasena** permite hacerlo en cualquier momento.
- Bloqueo temporal de cuenta tras 5 intentos fallidos y limite de fallos por IP; los fallos se registran en auditoria.
- Validacion de permisos en cada endpoint con `@PreAuthorize`.
- CORS restringido por `APP_CORS_ALLOWED_ORIGINS`.
- `JWT_SECRET` y `ADMIN_PASSWORD` son obligatorios; el backend no arranca sin ellos.
- El costo de compra (`precioCompra`) solo se expone a administradores.
- Se impide desactivar o degradar al ultimo administrador activo.
- Cabeceras de seguridad en Nginx (CSP, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy).
- Swagger/OpenAPI deshabilitados por defecto (`SWAGGER_ENABLED=false`); las rutas inexistentes devuelven `404`, no `500`.
- Exportaciones CSV neutralizan formulas (`=`, `+`, `-`, `@`, tabulador) sin alterar numeros negativos.
- El nombre de archivo de los reportes se sanea y los reportes desconocidos devuelven `400`.
- El stock solo cambia mediante ajustes de inventario, que quedan registrados en el kardex.
- MySQL publicado solo en `127.0.0.1:3307`; el backend corre sin privilegios de root, con sistema de archivos de solo lectura.
- HTTPS opcional con `docker-compose.https.yml`: redireccion `80 → 443`, TLS y HSTS; cookie de refresh `Secure`.
- Auditoria de acciones criticas (login, ventas, compras, ajustes, devoluciones, anulaciones, cambios de usuarios/productos).
- Dependencias al dia: `npm audit` sin vulnerabilidades y Spring Boot en una linea soportada.
- `.env.example` sin credenciales reales.
- Informe de auditoria: `docs/AUDITORIA_SEGURIDAD_2026-11-23.md`.

---

## HTTPS en produccion

El stack local usa HTTP. Para servir por TLS:

```powershell
# Certificado de prueba (o copia uno valido en ./certs)
powershell -ExecutionPolicy Bypass -File .\scripts\generate-self-signed-cert.ps1

# Levanta Nginx con TLS, HSTS y cookie Secure
docker compose -f docker-compose.yml -f docker-compose.https.yml up -d --build
```

Luego abre <https://localhost>. El override:

- publica `80` (redirige a HTTPS) y `443`;
- deja de publicar el backend en `8080`;
- activa `Strict-Transport-Security` y `REFRESH_COOKIE_SECURE=true`;
- restringe CORS a `APP_CORS_ALLOWED_ORIGINS_HTTPS` (por defecto `https://localhost`).

Para volver al modo HTTP local:

```powershell
docker compose up -d backend frontend
```

En un servidor real usa un certificado emitido por una CA (Let's Encrypt u otra)
y no el autofirmado.

---

## Respaldos

```powershell
# Respaldo comprimido en ./backups con retencion de 7 dias
powershell -ExecutionPolicy Bypass -File .\scripts\backup-mysql.ps1

# Retencion personalizada
powershell -ExecutionPolicy Bypass -File .\scripts\backup-mysql.ps1 -DiasRetencion 30
```

El script usa `mysqldump --single-transaction` dentro del contenedor y verifica la
copia con `docker cp`. Para restaurar (detiene escrituras y sobrescribe datos):

```powershell
gunzip -c backups\ferrek27-AAAAmmdd-HHmmss.sql.gz |
  docker exec -i ferrek27-db sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot ferrek27'
```

Guarda los respaldos cifrados en reposo (BitLocker, volumen cifrado o almacenamiento
con cifrado del proveedor) y prueba la restauracion periodicamente.

---

## Solucion de problemas

| Problema | Solucion |
|---|---|
| El backend no conecta a MySQL | Verificar que el contenedor `ferrek27-db` este `healthy` y que las contrasenas coincidan con `.env`. |
| Puerto ocupado | Cambiar `3307`, `8080` o `5173` en `docker-compose.yml`. |
| El frontend no ve la API | En Docker, Nginx redirige `/api` a `backend:8080`; en local, Vite usa el proxy de `vite.config.js`. |
| Error de JWT | `JWT_SECRET` debe tener al menos 32 caracteres. |
| La sesion se cierra sola | Verifica que el navegador acepte la cookie `ferrek27_refresh`; con HTTPS debe usarse `REFRESH_COOKIE_SECURE=true`. |
| HTTPS no responde | Ejecuta el override `docker-compose.https.yml`, revisa que `certs/fullchain.pem` y `certs/privkey.pem` existan y que los puertos 80/443 esten libres. |
| Contrasena rechazada | Debe tener al menos 10 caracteres e incluir mayuscula, minuscula, numero y simbolo. |
| La aplicacion bloquea todo y pide cambiar la contrasena | Es el cambio inicial obligatorio. Define una clave nueva; hasta completarlo la API responde `403`. |
| Forzar el cambio en una instalacion existente | Pon `debe_cambiar_contrasena = TRUE` para ese usuario en la tabla `usuarios`, o restablece su contraseña desde **Empleados**. |
| Reiniciar datos | `docker compose down -v` **borra todos los datos** del volumen. Haz respaldo antes y no lo uses en produccion. |

---

## Licencia

Proyecto academico / comercial de uso libre para FerreK27.
