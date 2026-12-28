# Auditoría de seguridad — FerreK27

| Campo | Valor |
|---|---|
| Fecha | 2026-11-23 |
| Alcance | Backend Spring Boot, frontend React/Nginx, base de datos MySQL, despliegue Docker Compose |
| Entorno | Local (`http://localhost:5173`, `http://localhost:8080`, MySQL `localhost:3307`) |
| Versión | Código local sin control de versiones (sin repositorio git) |
| Metodología | Revisión de código + pruebas dinámicas en vivo + revisión de configuración y dependencias |
| Resultado | 18 hallazgos: 4 altos, 10 medios, 4 bajos. Los 18 cerrados y verificados (FK27-01 a FK27-18); observaciones O1, O2, O6 y O10 cerradas. |

> Documento de uso interno. No contiene contraseñas ni secretos reales.

---

## 1. Resumen ejecutivo

FerreK27 tiene una base de seguridad razonable: la autorización por roles está
aplicada en el servidor con `@PreAuthorize` en todos los controladores, los
precios y totales se calculan en el backend, las consultas son parametrizadas
(JPA) y las contraseñas usan BCrypt. No se encontraron inyecciones SQL,
ejecución remota de código ni endpoints administrativos abiertos.

Sin embargo, **la gestión del ciclo de vida de la sesión es el punto más
débil**: un token JWT sigue siendo aceptado después de desactivar al usuario o
de cerrar sesión. Esto significa que un empleado despedido, o un atacante que
robe un token, conserva acceso hasta 24 horas. A esto se suman una política
CORS que refleja cualquier origen con credenciales, secretos por defecto en la
configuración y exposición del costo de compra a los empleados.

Ningún hallazgo permite, por sí solo, comprometer el sistema sin credenciales
válidas. Pero varios se combinan: token de larga duración + CORS permisivo +
`localStorage` + ausencia de CSP elevan el riesgo real de robo y reutilización
de sesión.

> **Actualización 2026-11-23.** Los 18 hallazgos fueron corregidos y
> verificados en vivo. La revocación de tokens por `token_version`, el refresh
> token rotativo en cookie HttpOnly, el bloqueo temporal de cuentas, las
> cabeceras de seguridad, el apagado de Swagger, el CSV seguro, el control de
> stock por kardex, el nombre de archivo saneado, las dependencias actualizadas
> y el despliegue HTTPS opcional con HSTS están activos. De las observaciones,
> O1, O2, O6 y O10 quedaron cerradas; O3 y O5 se mantienen como recomendaciones
> de proceso.

### Distribución por severidad

| Severidad | Cantidad | IDs |
|---|---|---|
| Alta | 4 | FK27-01, FK27-02, FK27-03, FK27-04 |
| Media | 10 | FK27-05 … FK27-14 |
| Baja | 4 | FK27-15 … FK27-18 |

### Estado de remediación

El 2026-11-23 se aplicaron y verificaron en vivo los arreglos inmediatos y los
hallazgos medios de endurecimiento:

| Hallazgo | Estado | Verificación |
|---|---|---|
| FK27-01 | **Cerrado** | Token de usuario desactivado → `401` |
| FK27-02 | **Cerrado** | Token reutilizado tras logout → `401` |
| FK27-03 | **Cerrado** | Preflight desde `http://evil.example` sin `Access-Control-Allow-Origin` |
| FK27-04 | **Cerrado** | `JWT_SECRET` y `ADMIN_PASSWORD` obligatorios; sin valores por defecto |
| FK27-05 | **Cerrado** | Empleado sin `precioCompra`; administrador sí lo ve |
| FK27-06 | **Cerrado** | `/swagger-ui.html` y `/v3/api-docs` → `404` por defecto |
| FK27-07 | **Cerrado** | Error 500 con referencia, sin mensaje interno |
| FK27-08 | **Cerrado** | 5 fallos → cuenta bloqueada 15 min; login correcto devuelve `429`; `LOGIN_FALLIDO` auditado |
| FK27-09 | **Cerrado** | Celdas CSV con `=`, `+`, `-`, `@`, tab o CR se neutralizan con `'`; números negativos se conservan |
| FK27-10 | **Cerrado** | CSP, XFO, XCTO, Referrer-Policy y Permissions-Policy presentes |
| FK27-11 | **Cerrado** | MySQL escucha solo en `127.0.0.1:3307` |
| FK27-12 | **Cerrado** | Proceso Java corre como `uid=100(app)`; raíz de solo lectura y `cap_drop: ALL` |
| FK27-13 | **Cerrado** | Desactivar o degradar al único admin → `400` |
| FK27-14 | **Cerrado** | Access token de 15 min; refresh rotativo en cookie `HttpOnly`, `SameSite=Strict`; reuso revoca la familia; logout y cambio de contraseña invalidan |
| FK27-15 | **Cerrado** | Nombre de archivo saneado y `Content-Disposition` con `filename*`; reporte no soportado → `400` |
| FK27-16 | **Cerrado** | Spring Boot 3.5.16, jjwt 0.12.7, springdoc 2.8.17, React Router 7 y Vite 7; `npm audit` sin vulnerabilidades |
| FK27-17 | **Cerrado** | `docker-compose.https.yml` con TLS, redirección 80→443, HSTS y cookie `Secure` |
| FK27-18 | **Cerrado** | Editar stock por `PUT /api/productos` → `400`; solo cambia por `/api/inventario/ajuste` y deja kardex |
| O1 | **Cerrado** | Sin token o token inválido → `401` |
| O2 | **Cerrado** | Contraseña mínima de 10 caracteres con mayúscula, minúscula, número y símbolo; máximo 72 bytes (BCrypt) |
| O6 | **Cerrado** | Cambio obligatorio en el primer acceso: la API responde `403` hasta completarlo; página dedicada y tokens renovados |
| O10 | **Cerrado** | `scripts/backup-mysql.ps1` con retención y restauración de prueba verificada |

Los 18 hallazgos están cerrados. Las observaciones O3 (caducidad e historial de
contraseñas) y O5 (control de versiones) se mantienen como recomendaciones de
proceso, no como vulnerabilidades abiertas.

### Prioridad inmediata (completada)

1. ~~Rechazar tokens de usuarios desactivados (FK27-01).~~
2. ~~Invalidar tokens al cerrar sesión o cambiar contraseña (FK27-02).~~
3. ~~Restringir CORS a orígenes conocidos (FK27-03).~~
4. ~~Eliminar secretos y credenciales por defecto (FK27-04).~~
5. ~~Ocultar `precioCompra` a empleados (FK27-05).~~
6. ~~Errores genéricos sin detalles internos (FK27-07).~~

---

## 2. Alcance y metodología

### 2.1 Componentes revisados

- `backend/src/main/java/com/ferrek27/**` (controladores, servicios, seguridad,
  DTO, mappers, repositorios, manejo de errores).
- `backend/src/main/resources/application.yml` y migración Flyway.
- `frontend/src/**` (contexto de autenticación, cliente axios, rutas).
- `frontend/nginx.conf`, `Dockerfile` de backend y frontend.
- `docker-compose.yml`, `.env`, `.gitignore`.
- Dependencias Maven y npm.

### 2.2 Pruebas dinámicas

Se ejecutaron pruebas contra el stack real con MySQL. Se creó un producto y un
empleado temporales para validar control de acceso y exposición de datos; ambos
fueron eliminados al finalizar (ver sección 8).

| # | Prueba | Resultado observado | Veredicto |
|---|---|---|---|
| 1 | Login admin | 200 + JWT | OK |
| 2 | Empleado → `GET /api/usuarios` | 403 | OK |
| 3 | Empleado → `GET /api/reportes/resumen` | 403 | OK |
| 4 | Empleado → `POST /api/productos` | 403 | OK |
| 5 | Empleado → `GET /api/ventas` | 200 | OK |
| 6 | Empleado → `GET /api/productos` | 200, incluye `precioCompra` | **FK27-05** |
| 7 | Token de usuario desactivado | 200 | **FK27-01** |
| 8 | Token reutilizado tras logout | 200 | **FK27-02** |
| 9 | Token manipulado | 403 | **FK27-01 / O1** |
| 10 | Sin token | 403 | **O1** |
| 11 | CORS desde `http://evil.example` | 200, ACAO reflejado, ACAC `true` | **FK27-03** |
| 12 | Swagger sin token | 200 | **FK27-06** |
| 13 | `/actuator/env` sin token | 403 | OK |
| 14 | Búsqueda con payload SQLi | 200 sin error | OK |
| 15 | Cabeceras del frontend | Sin CSP, XFO, XCTO ni HSTS | **FK27-10** |
| 16 | `npm audit --omit=dev` | 2 moderadas (`react-router`) | **FK27-16** |

### 2.3 Limitaciones

- No se realizó prueba de carga ni de denegación de servicio.
- No se probó con TLS porque el entorno local no lo usa.
- No se hizo análisis de composición de dependencias Java con CVE feed
  (requiere `OWASP Dependency-Check` o similar).
- El código no está en git, por lo que no hay historial ni comparación con
  versiones anteriores.

---

## 3. Hallazgos detallados

### FK27-01 — El token sigue válido tras desactivar al usuario

| | |
|---|---|
| **Severidad** | Alta |
| **Componente** | `security/JwtAuthenticationFilter.java` (líneas 39-47) |
| **Evidencia** | Empleado desactivado con `PATCH /api/usuarios/{id}/estado?estado=false`; su token siguió devolviendo `200` en `GET /api/productos`. |

**Estado:** **Cerrado** el 2026-11-23. El filtro exige usuario activo y versión de token válida; un token inválido devuelve `401`.

**Descripción.** `CustomUserDetailsService` marca correctamente al usuario como
`disabled`, pero el filtro JWT solo comprueba `jwtService.isTokenValid(token,
userDetails)`, que valida firma y expiración, no el estado de la cuenta. El
filtro tampoco rechaza el token: continúa la cadena sin autenticación.

**Impacto.** Un empleado despedido o una cuenta comprometida mantiene acceso
completo a sus funciones hasta que expire el token (24 h por defecto). Puede
seguir vendiendo, consultando stock y operando el punto de venta.

**Remediación.**

```java
UserDetails userDetails = userDetailsService.loadUserByUsername(username);
if (userDetails.isEnabled() && jwtService.isTokenValid(token, userDetails)) {
    // autenticar
}
```

Además, si se recibe un token y es inválido, responder `401` en lugar de
continuar como anónimo (ver O1).

**Verificación.** Desactivar un usuario de prueba y reutilizar su token: debe
responder `401`. Reactivarlo y hacer login de nuevo: `200`.

---

### FK27-02 — El token es reutilizable después del logout

| | |
|---|---|
| **Severidad** | Alta |
| **Componente** | `auth/service/AuthService.java` (logout, líneas 57-59) |
| **Evidencia** | `POST /api/auth/logout` → `200`; el mismo token volvió a devolver `200` en `GET /api/productos`. |

**Estado:** **Cerrado** el 2026-11-23. `token_version` se incrementa en logout, cambio de contraseña y desactivación; los tokens anteriores dejan de ser válidos.

**Descripción.** El logout solo escribe un registro de auditoría. Al ser JWT
sin estado, no existe denylist ni versión de token, por lo que el token sigue
siendo válido hasta su expiración.

**Impacto.** Si un token se filtra (XSS, equipo compartido, historial, proxy),
el logout no lo neutraliza. El usuario cree haber cerrado sesión pero la
credencial sigue activa.

**Remediación.** Elegir una de estas opciones:

1. **Versión de token** (recomendada, sin infraestructura extra):
   - Añadir columna `token_version INT NOT NULL DEFAULT 0` a `usuarios`
     mediante Flyway `V2__sesion_segura.sql`.
   - Incluir `tv` como claim en el JWT.
   - En el filtro, comparar `claims.get("tv")` con `usuario.getTokenVersion()`.
   - Incrementar `token_version` en logout, cambio de contraseña y
     desactivación.
2. **Denylist de `jti`** en Redis con TTL igual a la expiración.
3. **Access token corto (15 min) + refresh token rotativo** con revocación.

**Verificación.** Logout y reutilización del token: `401`.

---

### FK27-03 — CORS refleja cualquier origen con credenciales

| | |
|---|---|
| **Severidad** | Alta (explotabilidad condicionada) |
| **Componente** | `config/SecurityConfig.java` (líneas 71-76) |
| **Evidencia** | Preflight `OPTIONS /api/productos` con `Origin: http://evil.example` → `200`, `Access-Control-Allow-Origin: http://evil.example`, `Access-Control-Allow-Credentials: true`. |

**Estado:** **Cerrado** el 2026-11-23. CORS restringido a `APP_CORS_ALLOWED_ORIGINS` (por defecto `localhost:5173`) y sin credenciales.

**Descripción.** Se usa `setAllowedOriginPatterns(List.of("*"))` junto con
`setAllowCredentials(true)`. Spring refleja el origen recibido, lo que equivale
a confiar en cualquier sitio web.

**Impacto.** Cualquier página maliciosa puede invocar la API desde el navegador
de la víctima. Hoy el token vive en `localStorage`, que no se envía
automáticamente entre orígenes, lo que reduce la explotación directa. Pero el
control es incorrecto y se vuelve crítico si en el futuro se usan cookies,
sesiones o credenciales automáticas. También facilita ataques si el atacante ya
dispone del token.

**Remediación.**

```java
configuration.setAllowedOrigins(List.of(
        "http://localhost:5173",
        "https://ferrek27.tudominio.com"));
configuration.setAllowCredentials(false); // si solo se usa Bearer
```

Idealmente, leer los orígenes permitidos de una variable de entorno
(`APP_CORS_ALLOWED_ORIGINS`) y no usar comodines.

**Verificación.** Preflight desde un origen no permitido: sin
`Access-Control-Allow-Origin`. Desde el origen permitido: cabecera correcta.

---

### FK27-04 — Secretos y credenciales por defecto en la configuración

| | |
|---|---|
| **Severidad** | Alta |
| **Componente** | `application.yml` (líneas 31-37), `docker-compose.yml` (líneas 33-38) |
| **Evidencia** | Revisión de código: `JWT_SECRET` tiene un valor por defecto público; `ADMIN_PASSWORD` cae a `Admin123*`; la contraseña de BD cae a `ferrek27_pass`. |

**Estado:** **Cerrado** el 2026-11-23. `JWT_SECRET` y `ADMIN_PASSWORD` son obligatorios; el backend falla al arrancar si faltan o si el secreto es débil o de ejemplo.

**Descripción.** Si `.env` falta, está incompleto o tiene un error de nombre,
la aplicación arranca igualmente con un secreto JWT conocido y un
administrador con contraseña conocida.

**Impacto.** Un atacante que conozca el código puede firmar tokens válidos con
rol `ADMIN` (suplantación total) o entrar con las credenciales por defecto. Es
un riesgo latente: en el entorno actual `.env` está presente y los valores se
sobrescriben, pero el fallback inseguro permanece.

**Remediación.**

```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    expiration-ms: ${JWT_EXPIRATION:3600000}
  admin:
    password: ${ADMIN_PASSWORD}
```

- Validar al arrancar que el secreto exista, tenga ≥ 32 bytes y no sea el valor
  de ejemplo (`@PostConstruct` o `@ConfigurationProperties` + `@Validated`).
- Fallar el arranque si falta (`IllegalStateException`), no continuar.
- Forzar cambio de contraseña del administrador en el primer inicio.
- No incluir `ADMIN_PASSWORD` por defecto en `docker-compose.yml`.

**Verificación.** Arrancar sin `JWT_SECRET`: el backend debe fallar con un
mensaje claro, no iniciar con un valor por defecto.

---

### FK27-05 — El empleado ve el precio de compra

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `producto/dto/ProductoDTO.java`, `producto/mapper/ProductoMapper.java` |
| **Evidencia** | `GET /api/productos` con token de empleado devolvió `"precioCompra"`. |

**Estado:** **Cerrado** el 2026-11-23. El costo se anula para no administradores y se omite del JSON.

**Descripción.** El mismo DTO se usa para administradores y empleados, por lo
que el costo y el margen se envían al punto de venta.

**Impacto.** Fuga de información financiera sensible. Un empleado puede calcular
márgenes, negociar con clientes o compartir costos con la competencia. No
permite modificar datos, pero sí revela información reservada.

**Remediación.** Mapeo según rol:

```java
boolean esAdmin = SecurityUtils.hasRole("ADMIN");
ProductoDTO dto = ProductoMapper.toDTO(producto);
if (!esAdmin) {
    dto.setPrecioCompra(null);
}
```

Añadir `@JsonInclude(JsonInclude.Include.NON_NULL)` al DTO o crear un
`ProductoEmpleadoDTO` sin costos. Aplicar lo mismo en búsqueda, stock y
listados.

**Verificación.** Login empleado → respuesta sin `precioCompra`; login admin →
campo presente.

---

### FK27-06 — Swagger y OpenAPI son públicos

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `config/SecurityConfig.java` (línea 42), `application.yml` |
| **Evidencia** | `GET /swagger-ui/index.html` sin token → `200`; `/v3/api-docs` → `200`. |

**Estado:** **Cerrado** el 2026-11-23. `springdoc.api-docs.enabled` y `springdoc.swagger-ui.enabled` se controlan con `SWAGGER_ENABLED`, por defecto `false`. Ambas rutas devuelven `404`; se habilita solo en desarrollo con `SWAGGER_ENABLED=true`. Además, las rutas inexistentes ahora devuelven `404` en lugar de `500`.

**Descripción.** La documentación interactiva y el esquema OpenAPI están
abiertos a cualquiera.

**Impacto.** Entrega a un atacante el mapa completo de endpoints, parámetros,
roles y modelos, reduciendo el esfuerzo de reconocimiento.

**Remediación.** Deshabilitar en producción:

```yaml
springdoc:
  api-docs:
    enabled: ${SWAGGER_ENABLED:false}
  swagger-ui:
    enabled: ${SWAGGER_ENABLED:false}
```

Y exigir autenticación para Swagger en el perfil de producción, o exponerlo
solo en la red interna.

**Verificación.** En producción, `/swagger-ui/index.html` y `/v3/api-docs`
deben devolver `401` o `404`.

---

### FK27-07 — Los errores 500 filtran mensajes internos

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `exception/GlobalExceptionHandler.java` (línea 62) |
| **Evidencia** | Revisión de código: `"Error interno: " + ex.getMessage()`. |

**Estado:** **Cerrado** el 2026-11-23. La respuesta devuelve una referencia; el detalle se registra en el log del servidor.

**Descripción.** El manejador genérico devuelve el mensaje de la excepción al
cliente.

**Impacto.** Puede revelar nombres de clases, rutas, detalles de SQL,
restricciones de base de datos o configuración interna. Facilita el
reconocimiento y la explotación.

**Remediación.**

```java
@ExceptionHandler(Exception.class)
public ResponseEntity<Map<String, Object>> general(Exception ex) {
    String referencia = UUID.randomUUID().toString();
    log.error("Error no controlado [{}]", referencia, ex);
    return build(HttpStatus.INTERNAL_SERVER_ERROR,
            "Error interno. Referencia: " + referencia, null);
}
```

El detalle completo queda solo en los logs del servidor.

**Verificación.** Forzar un error 500 y comprobar que la respuesta no contiene
trazas ni mensajes internos.

---

### FK27-08 — Sin límite de intentos, bloqueo ni auditoría de fallos de login

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `auth/service/AuthService.java`, cadena de seguridad |
| **Evidencia** | Revisión de código: no hay contador, bloqueo ni registro de intentos fallidos; solo se audita el login exitoso. |

**Estado:** **Cerrado** el 2026-11-23. `LoginRateLimiter` limita fallos por IP (100/15 min); la cuenta se bloquea 15 minutos tras 5 fallos (`intentos_fallidos`, `bloqueado_hasta`, Flyway V3); cada fallo se audita como `LOGIN_FALLIDO`. El login bloqueado responde `429`.

**Descripción.** No existe rate limiting, bloqueo temporal de cuenta ni
registro de intentos fallidos.

**Impacto.** Permite fuerza bruta y credential stuffing sin detección. Las
contraseñas de 6 caracteres (O2) agravan el problema. La ausencia de auditoría
impide investigar incidentes.

**Remediación.**

- Rate limit por IP y por usuario (Bucket4j o Resilience4j), p. ej. 5 intentos
  por minuto y 20 por hora.
- Bloqueo temporal tras N fallos (`intentos_fallidos`, `bloqueado_hasta` en
  `usuarios`, vía Flyway).
- Auditar `LOGIN_FALLIDO` con usuario/IP, sin revelar si el usuario existe.
- Mantener el mensaje genérico `Credenciales invalidas`.
- Considerar CAPTCHA tras varios fallos.

**Verificación.** 10 intentos fallidos seguidos → `429` o bloqueo temporal;
registro en `auditoria`.

---

### FK27-09 — Inyección de fórmulas en las exportaciones CSV

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `reporte/service/ReporteExportService.java` (líneas 153-166) |
| **Evidencia** | Revisión de código: solo se escapan comillas y separadores, no prefijos de fórmula. |

**Estado:** **Cerrado** el 2026-11-23. `ReporteExportService.celdaCsv` prefija con `'` las celdas que empiezan por `=`, `+`, `-`, `@`, tabulador o retorno de carro (salvo números simples) y se aplica a encabezados y filas. Los XLSX ya se escriben como texto con POI.

**Descripción.** Una celda que empiece por `=`, `+`, `-`, `@`, tabulador o
retorno de carro puede interpretarse como fórmula al abrir el CSV en Excel o
LibreOffice.

**Impacto.** Si un nombre de producto, proveedor o cliente contiene una fórmula
maliciosa, al abrir el reporte puede ejecutarse una carga remota (DDE), exfiltrar
datos o mostrar contenido engañoso.

**Remediación.**

```java
private String celdaCsv(String valor) {
    if (valor == null) return "";
    String v = valor;
    if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
        v = "'" + v;
    }
    v = v.replace("\"", "\"\"");
    return (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r"))
            ? "\"" + v + "\"" : v;
}
```

Sanear también los encabezados y aplicar la misma lógica a XLSX si se aceptan
textos libres.

**Verificación.** Crear un producto llamado `=2+2` y exportar: la celda debe
mostrarse como texto, sin evaluarse.

---

### FK27-10 — Faltan cabeceras de seguridad en el frontend

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `frontend/nginx.conf` |
| **Evidencia** | `GET /` sin `Content-Security-Policy`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy` ni HSTS. |

**Estado:** **Cerrado** el 2026-11-23. `frontend/nginx.conf` envía CSP, XFO `DENY`, XCTO `nosniff`, Referrer-Policy `no-referrer` y Permissions-Policy; HSTS queda listo para activarse con HTTPS.

**Descripción.** Nginx sirve la SPA sin cabeceras defensivas.

**Impacto.** Mayor superficie para clickjacking, sniffing de tipos MIME y
ejecución de scripts inyectados; sin CSP, un XSS tiene menos barreras y puede
robar el token de `localStorage`.

**Remediación.** En el bloque `server` de `nginx.conf`:

```nginx
add_header X-Frame-Options "DENY" always;
add_header X-Content-Type-Options "nosniff" always;
add_header Referrer-Policy "no-referrer" always;
add_header Permissions-Policy "geolocation=(), microphone=(), camera=()" always;
add_header Content-Security-Policy "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; img-src 'self' data:; font-src 'self' data: https://fonts.gstatic.com; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'" always;
# Solo si se sirve por HTTPS:
# add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
```

Validar la CSP con la consola del navegador para no romper la carga de assets.

**Verificación.** `curl -I http://localhost:5173/` muestra las cabeceras.

---

### FK27-11 — MySQL publicado en todas las interfaces

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `docker-compose.yml` (línea 12) |
| **Evidencia** | `docker compose ps` muestra `0.0.0.0:3307->3306/tcp` y `[::]:3307->3306/tcp`. |

**Estado:** **Cerrado** el 2026-11-23. El puerto se publica como `127.0.0.1:3307:3306`; `docker compose ps` confirma solo loopback.

**Descripción.** El puerto de MySQL se publica en todas las interfaces de red,
no solo en loopback. La imagen oficial crea el usuario de aplicación como
`'ferrek27_user'@'%'`.

**Impacto.** Cualquier equipo de la red local puede intentar conectarse a la
base de datos. Con una contraseña débil o reutilizada, el impacto sería
compromiso total de los datos.

**Remediación.**

```yaml
ports:
  - "127.0.0.1:3307:3306"
```

O eliminar `ports` y acceder con `docker compose exec mysql ...`. Añadir
firewall a nivel de host si se necesita acceso remoto.

**Verificación.** `Get-NetTCPConnection -LocalPort 3307` debe mostrar solo
`127.0.0.1`, y un equipo de la LAN no debe poder conectar.

---

### FK27-12 — El backend se ejecuta como root

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `backend/Dockerfile` |
| **Evidencia** | `docker compose logs backend`: `started by root in /app`. |

**Estado:** **Cerrado** el 2026-11-23. La imagen crea el usuario `app` y el proceso corre como `uid=100(app)`. En Compose: `no-new-privileges`, `cap_drop: ALL`, `read_only: true` y `tmpfs: /tmp`.

**Descripción.** La imagen runtime no define usuario, por lo que el proceso Java
corre como `root` dentro del contenedor.

**Impacto.** Ante una vulnerabilidad de ejecución de código o un contenedor
comprometido, el atacante obtiene privilegios máximos dentro del contenedor y
más facilidades para escapar o persistir.

**Remediación.**

```dockerfile
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build --chown=app:app /app/target/*.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]
```

En Compose, añadir:

```yaml
security_opt:
  - no-new-privileges:true
cap_drop:
  - ALL
read_only: true
tmpfs:
  - /tmp
```

**Verificación.** `docker exec ferrek27-backend id` → `uid` distinto de `0`.

---

### FK27-13 — No se protege al último administrador

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `user/service/UsuarioService.java` (actualizar, cambiarEstado) |
| **Evidencia** | Revisión de código: no se cuenta a los administradores activos antes de desactivar o cambiar el rol. |

**Estado:** **Cerrado** el 2026-11-23. `UsuarioService.actualizar` y `cambiarEstado` cuentan administradores activos y rechazan la operación con `400` si quedaría ninguno.

**Descripción.** Un administrador puede desactivarse a sí mismo o degradar al
único administrador activo.

**Impacto.** El sistema queda sin acceso administrativo; se requiere intervenir
la base de datos para recuperarlo. También puede ser un vector de sabotaje
interno.

**Remediación.**

```java
boolean dejaDeSerAdminActivo =
        usuario.getRol() == Rol.ADMIN && Boolean.TRUE.equals(usuario.getEstado())
        && (!estado || request.getRol() != Rol.ADMIN);

if (dejaDeSerAdminActivo
        && usuarioRepository.countByRolAndEstadoTrue(Rol.ADMIN) <= 1) {
    throw new BusinessException(
            "No se puede dejar el sistema sin administradores activos");
}
```

Aplicar la misma comprobación en `actualizar` y `cambiarEstado`.

**Verificación.** Intentar desactivar al único admin → `400`.

---

### FK27-14 — JWT de 24 horas almacenado en `localStorage`

| | |
|---|---|
| **Severidad** | Media |
| **Componente** | `frontend/src/context/AuthContext.jsx`, `application.yml` |
| **Evidencia** | `localStorage.setItem(TOKEN_KEY, data.token)`; expiración por defecto `86400000` ms. |

**Estado:** **Cerrado** el 2026-11-23. El access token dura 15 minutos (`JWT_EXPIRATION=900000`) y el refresh token se guarda hasheado en `refresh_tokens`, viaja en una cookie `HttpOnly`, `SameSite=Strict`, `Path=/api/auth` y rota en cada uso. El reuso de un token revocado invalida toda la familia; logout, cambio de contraseña y desactivación revocan los refresh tokens. El frontend renueva al cargar y ante un `401` una sola vez. El access token sigue en `localStorage` por compatibilidad, pero su vida corta y la CSP reducen la ventana de abuso.

**Descripción.** El token se guarda en `localStorage` con una vida de 24 horas,
sin refresh ni rotación.

**Impacto.** Cualquier XSS puede leer el token y reutilizarlo durante un día
completo. Al no haber revocación (FK27-02), el robo es persistente. En equipos
compartidos, el token queda en el navegador.

**Remediación.**

- Reducir el access token a 15-60 minutos y usar refresh token rotativo.
- Valorar cookie `HttpOnly; Secure; SameSite=Strict` con protección CSRF.
- Si se mantiene `localStorage`, añadir CSP estricta (FK27-10) y limpiar el
  token al cerrar pestaña si el negocio lo permite.
- Implementar revocación (FK27-02).

**Verificación.** El token expira en el plazo configurado y no se acepta
después; el refresh rota y el anterior se invalida.

---

### FK27-15 — Nombre de archivo de reporte sin sanitizar

| | |
|---|---|
| **Severidad** | Baja |
| **Componente** | `reporte/controller/ReporteController.java` (líneas 107-111) |
| **Evidencia** | `reporte` se concatena directamente en `Content-Disposition`. |

**Estado:** **Cerrado** el 2026-11-23. `ReporteController` sanea el nombre a `[A-Za-z0-9_-]`, usa `ContentDisposition.attachment().filename(..., UTF_8)` y solo acepta los reportes de la lista blanca de `ReporteExportService`; un valor desconocido devuelve `400`.

**Descripción.** El parámetro `reporte` se usa para construir el nombre del
archivo descargado sin validar caracteres.

**Impacto.** Nombres extraños o intentos de inyección de cabeceras. Spring suele
rechazar CR/LF, lo que limita el impacto, pero el control es incorrecto.

**Remediación.**

```java
String seguro = reporte.replaceAll("[^A-Za-z0-9_-]", "_");
String archivo = "reporte-" + seguro + "-" + fecha + "." + extension;
ContentDisposition cd = ContentDisposition.attachment()
        .filename(archivo, StandardCharsets.UTF_8).build();
return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
        .contentType(mediaType)
        .body(contenido);
```

Además, validar `reporte` contra una lista blanca de reportes permitidos.

**Verificación.** `?reporte=../../x` genera un nombre seguro y no altera la
cabecera.

---

### FK27-16 — Dependencias desactualizadas

| | |
|---|---|
| **Severidad** | Baja |
| **Componente** | `backend/pom.xml`, `frontend/package.json` |
| **Evidencia** | Spring Boot 3.2.5; `npm audit --omit=dev` → 2 moderadas (`react-router`, `react-router-dom`), corrección con salto mayor a v7. |

**Estado:** **Cerrado** el 2026-11-23. Actualizado a Spring Boot 3.5.16, jjwt 0.12.7, springdoc 2.8.17, React Router 7.18.6, Vite 7.3.8 y axios 1.x. `npm audit` y `npm audit --omit=dev` devuelven **0 vulnerabilidades**; `mvn test` y el build de Vite pasan.

**Descripción.** Spring Boot 3.2 ya no recibe soporte de la comunidad. El
frontend usa una versión de React Router con avisos de seguridad moderados.

**Impacto.** Exposición a CVEs corregidas en versiones posteriores y falta de
parches.

**Remediación.**

- Actualizar Spring Boot a una línea soportada (3.5.x o superior) y ejecutar
  `mvn test`.
- Actualizar `react-router-dom` a v7 y validar rutas.
- Añadir `OWASP Dependency-Check` o `Trivy` al pipeline.
- Fijar imágenes por digest.

**Verificación.** `npm audit --omit=dev` sin altas/críticas y build/test verdes.

---

### FK27-17 — Sin HTTPS/TLS

| | |
|---|---|
| **Severidad** | Baja (alta en producción) |
| **Componente** | `docker-compose.yml`, `nginx.conf` |
| **Evidencia** | Todo el stack se sirve por HTTP en `localhost`. |

**Estado:** **Cerrado** el 2026-11-23. `docker-compose.https.yml` + `frontend/nginx-https.conf` añaden terminación TLS, redirección `80 → 443`, HSTS y cookie `Secure`; `scripts/generate-self-signed-cert.ps1` genera un certificado de prueba. Verificado en vivo con `https://localhost`.

**Descripción.** No hay terminación TLS ni redirección a HTTPS.

**Impacto.** En una red real, credenciales y tokens viajan en claro y pueden
interceptarse. Sin HTTPS no se puede aplicar HSTS ni cookies `Secure`.

**Remediación.** Terminar TLS en Nginx, Caddy o Traefik con certificado válido;
redirigir `80 → 443`; añadir HSTS; marcar cookies como `Secure`. En local puede
mantenerse HTTP, pero documentar que es solo desarrollo.

**Verificación.** `https://` responde con certificado válido y HTTP redirige.

---

### FK27-18 — La edición de producto modifica el stock sin registro en kardex

| | |
|---|---|
| **Severidad** | Baja |
| **Componente** | `producto/service/ProductoService.java` (línea 109) |
| **Evidencia** | `actualizar()` hace `producto.setStock(request.getStock())` sin crear movimiento de inventario. |

**Estado:** **Cerrado** el 2026-11-23. `ProductoService.actualizar` rechaza con `400` cualquier cambio de stock; el formulario deshabilita el campo en edición y remite a Inventario. Los ajustes pasan por `/api/inventario/ajuste`, que registra el movimiento en el kardex.

**Descripción.** El formulario de edición de producto permite cambiar el stock
directamente, sin generar un movimiento en `movimientos_inventario`.

**Impacto.** Los ajustes de inventario quedan invisibles en el kardex. Esto
rompe la trazabilidad y permite ocultar faltantes o diferencias sin justificación,
debilitando la auditoría de datos.

**Remediación.** Separar la edición de datos maestros del ajuste de stock:

- Ignorar `stock` en `actualizar()` (o rechazar el cambio si difiere).
- Exigir que los ajustes pasen por `/api/inventario/ajuste`, que ya registra el
  movimiento con motivo y usuario.
- Si se permite el cambio, generar un movimiento `AJUSTE` con el motivo.

**Verificación.** Editar un producto sin cambiar stock: kardex sin cambios.
Ajustar stock por el endpoint de inventario: movimiento registrado.

---

## 4. Observaciones adicionales

| ID | Observación | Recomendación |
|---|---|---|
| O1 | Las peticiones sin token o con token inválido devuelven `403` en lugar de `401`. | Configurar `AuthenticationEntryPoint` para devolver `401` JSON. |
| O2 | **Cerrada el 2026-11-23.** La contraseña mínima es de 10 caracteres y exige mayúscula, minúscula, número y símbolo; máximo 72 bytes por BCrypt. | Mantener la política al crear y actualizar usuarios. |
| O3 | No hay política de expiración o reutilización de contraseñas. | Recomendación de proceso: añadir caducidad e historial si el negocio lo requiere. |
| O4 | El login exitoso y el fallido se auditan con IP (FK27-08 cerrado). | Mantener y revisar periódicamente los `LOGIN_FALLIDO`. |
| O5 | No hay control de versiones (sin git). | Recomendación de proceso: `git init`, `.gitignore` ya existe, y añadir escaneo de secretos. |
| O6 | **Cerrada el 2026-11-23.** El administrador inicial y las cuentas creadas o restablecidas por un administrador deben cambiar la contraseña en su primer acceso; la API bloquea el resto de endpoints con `403` hasta completarlo. | Mantener `FORZAR_CAMBIO_INICIAL=true` en instalaciones nuevas. |
| O7 | `spring.jpa.open-in-view: false` y `ddl-auto: none` están bien configurados. | Mantener. |
| O8 | La eliminación de productos con historial desactiva en lugar de borrar. | Mantener; es una buena práctica de integridad. |
| O9 | El healthcheck y `restart: unless-stopped` están presentes. | Mantener. |
| O10 | **Cerrada el 2026-11-23.** `scripts/backup-mysql.ps1` genera respaldos comprimidos con retención y restauración probada. | Programar la tarea y guardar los respaldos cifrados en reposo. |

---

## 5. Controles positivos verificados

- Autorización en servidor con `@PreAuthorize` en todos los controladores
  (productos, usuarios, compras, ventas, devoluciones, inventario, reportes,
  auditoría).
- El empleado solo puede ver sus propias ventas; el filtro por propietario está
  en `VentaService` y se validó con IDOR.
- Precios, subtotales, impuestos y totales se calculan en el backend; el cliente
  no puede alterarlos.
- Cantidades validadas con `@Min(1)` y montos con `@DecimalMin("0.0")`.
- Sin SQL nativo ni concatenación de consultas; búsquedas parametrizadas.
- Contraseñas con BCrypt.
- JWT sin estado y rol recargado desde la base en cada petición.
- Esquema controlado por Flyway; `ddl-auto: none`.
- `open-in-view: false`.
- Eliminación segura de productos con historial (desactiva en vez de borrar).
- `/actuator/env` protegido; solo `health` es público.
- `.env` ignorado por git.
- Búsqueda con payload de inyección SQL devuelve `200` sin error.
- Contenedores con healthcheck y política de reinicio.
- El proxy de Nginx evita CORS en el flujo normal de la aplicación.

---

## 6. Plan de remediación priorizado

> **Estado al 2026-11-23:** los 18 hallazgos (FK27-01 a FK27-18) están cerrados
> y verificados. Las observaciones O1, O2, O4, O6, O7, O8, O9 y O10 están atendidas;
> O3 y O5 quedan como recomendaciones de proceso.

### Inmediato (0-7 días)

| Orden | Hallazgo | Esfuerzo | Impacto |
|---|---|---|---|
| 1 | FK27-01 rechazar usuarios desactivados | Bajo | Alto |
| 2 | FK27-02 revocación de token | Medio | Alto |
| 3 | FK27-03 restringir CORS | Bajo | Alto |
| 4 | FK27-04 eliminar secretos por defecto | Bajo | Alto |
| 5 | FK27-05 ocultar `precioCompra` | Bajo | Medio |
| 6 | FK27-07 errores genéricos | Bajo | Medio |

### Corto plazo (1-4 semanas)

| Orden | Hallazgo | Esfuerzo | Impacto |
|---|---|---|---|
| 7 | FK27-08 rate limiting y auditoría de fallos | Medio | Medio |
| 8 | FK27-10 cabeceras de seguridad | Bajo | Medio |
| 9 | FK27-11 MySQL en loopback | Bajo | Medio |
| 10 | FK27-12 backend no root | Bajo | Medio |
| 11 | FK27-13 protección del último admin | Bajo | Medio |
| 12 | FK27-18 stock solo por kardex | Bajo | Bajo |
| 13 | FK27-06 Swagger deshabilitado en producción | Bajo | Medio |
| 14 | FK27-09 CSV seguro | Bajo | Medio |

### Medio plazo (completado en la misma iteración)

| Orden | Hallazgo | Esfuerzo | Impacto |
|---|---|---|---|
| 15 | FK27-14 tokens cortos + refresh | Alto | Medio |
| 16 | FK27-15 nombre de archivo seguro | Bajo | Bajo |
| 17 | FK27-16 actualizar dependencias | Medio | Bajo |
| 18 | FK27-17 HTTPS + HSTS | Medio | Bajo/Medio en prod |
| 19 | O1-O10 observaciones | Variable | Variable |

---

## 7. Verificación posterior a la remediación

Ejecutado el 2026-11-23:

- `mvn test`: **19 pruebas, 0 fallos** (bloqueo de cuenta, último administrador, Swagger deshabilitado, CSV seguro, stock por kardex, refresh rotativo, reuso de token, logout, cambio de contraseña obligatorio, nombre de archivo y política de contraseñas).
- `docker compose up -d --build backend frontend`: tres servicios en estado `healthy`/`Up`.
- Migraciones Flyway `V2 — sesion segura`, `V3 — control intentos login`, `V4 — refresh tokens` y `V5 — cambio contrasena inicial`: aplicadas correctamente.
- Sonda de seguridad: **sin hallazgos** (`A1`, `A2`, `A4`, `A5`, `C4`, `C5`, `E2`–`E5` y `E7` en `OK`).
- Smoke test: todos los controles en `OK`; Swagger/OpenAPI `404` (deshabilitados).
- Pruebas en vivo: **16/16 OK** para los arreglos inmediatos (anexo 9.2) y verificación adicional de los medios:
  - `docker exec ferrek27-backend id` → `uid=100(app)`; `/app` es de solo lectura.
  - `docker compose ps` → MySQL en `127.0.0.1:3307` únicamente.
  - Cabeceras del frontend presentes (CSP, XFO, XCTO, Referrer-Policy, Permissions-Policy).
  - 5 fallos de login → cuenta bloqueada; login correcto → `429`.
  - Desactivar al único administrador → `400`.
  - `/swagger-ui.html`, `/v3/api-docs` y rutas inexistentes → `404`.
  - Producto con nombre `=2+2`: el CSV exportado contiene `'=2+2` y no la fórmula cruda.
  - Editar stock por `PUT /api/productos` → `400`; `/api/inventario/ajuste` cambia el stock y crea 1 movimiento de kardex.
  - Login → access token de 15 minutos y cookie `ferrek27_refresh` `HttpOnly`, `SameSite=Strict`, `Path=/api/auth`.
  - `POST /api/auth/refresh` → `200` y cookie rotada; reusar el token anterior → `401` y se revoca la familia completa.
  - Logout y cambio de contraseña → refresh posterior `401`.
  - Usuario nuevo → `debeCambiarContrasena=true`; operar antes de cambiarla → `403`; clave débil o igual a la actual → `400`.
  - Cambio de contraseña → `200`, tokens nuevos, token y refresh anteriores revocados; login con la clave vieja → `401`, con la nueva → `200` sin bloqueo.
  - `GET /api/reportes/export?reporte=../../etc/passwd` → `400`; descarga válida con nombre `reporte-inventario-*.csv`.
  - `npm audit` y `npm audit --omit=dev` → **0 vulnerabilidades**; build de Vite correcto.
  - HTTPS: `http://localhost` → `301` a `https://localhost`; HSTS presente; cookie de refresh con `Secure`; login, refresh y API por HTTPS → `200`.
  - Respaldo `mysqldump` comprimido y restaurado en una base temporal: 15 tablas y 1 usuario recuperados.
- Datos temporales eliminados: 1 administrador, 0 productos, 0 ventas, 0 movimientos.
- `maintena`: contenedores presentes y detenidos, sin cambios en sus datos.

Los 18 hallazgos y las observaciones O1, O2, O6 y O10 quedaron cerrados. O3 y
O5 se mantienen como recomendaciones de proceso.

---

## 8. Datos de prueba y limpieza

Durante la auditoría se crearon datos temporales para validar controles:

- Producto `AUDIT-001` (id 2): eliminado.
- Empleado `audit_temp` (id 2): eliminado.
- Registros de auditoría asociados al usuario 2: eliminados.

Estado final verificado de la base:

| Métrica | Valor |
|---|---|
| Usuarios | 1 (`admin`, `ADMIN`, activo) |
| Productos | 0 |
| Ventas | 0 |
| Movimientos de inventario | 0 |
| Registros de auditoría | 18 al cierre de la auditoría; 74 tras las pruebas de remediación (del administrador, intentos fallidos anónimos y pruebas del cambio de contraseña) |
| Refresh tokens | 0 tras la limpieza de sesiones de prueba |

Durante la verificación de los arreglos se crearon y eliminaron un producto y
empleados adicionales, junto con sus registros de auditoría y refresh tokens.
La tabla `refresh_tokens` se vació al final para no conservar sesiones de
prueba; los usuarios deberán iniciar sesión de nuevo.

---

## 9. Anexo — Evidencia de las pruebas en vivo

### 9.1 Antes de la remediación

Salida resumida de la sonda ejecutada el 2026-11-23:

```text
1. Login admin: OK
2. Producto creado id=2
3. Empleado creado id=2
4. Login empleado: OK
5. Empleado GET /productos -> 200; precioCompra expuesto=True
6. Empleado GET /usuarios -> 403 (esperado 403)
7. Empleado GET /reportes/resumen -> 403 (esperado 403)
8. Empleado POST /productos -> 403 (esperado 403)
9. Empleado GET /ventas -> 200 (esperado 200)
10. Token de empleado desactivado sigue accediendo -> 200 (hallazgo)
11. Token reutilizado tras logout -> 200 (hallazgo)
12. Token manipulado -> 403 (esperado 401)
13. Sin token -> 403 (esperado 401)
14. CORS preflight origen malicioso -> 200; ACAO=http://evil.example; ACAC=true
15. Swagger sin token -> 200
16. Actuator /env sin token -> 403
17. SQLi en busqueda -> 200
18. Cabeceras frontend: CSP=; XFO=; XCTO=; HSTS=
19. Producto de prueba eliminado
```

Dependencias del frontend:

```text
vulnerabilities: {"info":0,"low":0,"moderate":2,"high":0,"critical":0,"total":2}
react-router      severity=moderate  fix=react-router-dom@7.18.6 (major)
react-router-dom  severity=moderate  via=react-router
```

### 9.2 Después de la remediación

Sonda de seguridad (solo lectura):

```text
[OK] A1 Login admin -> HTTP 200
[OK] A2 Login con credenciales inexistentes -> HTTP 401
[OK] A5 Sin token a recurso protegido -> HTTP 401
[OK] A4 Token manipulado -> HTTP 401
[OK] C5 Actuator /env protegido -> HTTP 401
[OK] E7 CORS no refleja origen malicioso -> ACAO= ACAC=
[OK] C4 Swagger publico -> HTTP 404 (deshabilitado)
[OK] E2 Content-Security-Policy -> presente
[OK] E3 X-Frame-Options -> DENY
[OK] E4 X-Content-Type-Options -> nosniff
[OK] E5 Referrer-Policy -> no-referrer
```

Resultado: **sin hallazgos**.

Verificación de los hallazgos medios y FK27-06:

```text
[OK] Backend sin root: uid=100(app) gid=101(app)
[OK] /app de solo lectura
[OK] MySQL publicado solo en 127.0.0.1:3307
[OK] Cabeceras CSP/XFO/XCTO/Referrer-Policy/Permissions-Policy presentes
[OK] Desactivar al ultimo admin -> HTTP 400
[OK] 5 intentos fallidos -> HTTP 401 (cada uno)
[OK] Login correcto tras bloqueo -> HTTP 429
[OK] /swagger-ui.html y /v3/api-docs -> HTTP 404
[OK] Ruta inexistente -> HTTP 404 (antes 500)
[OK] CSV con nombre "=2+2" -> celda "'=2+2"; sin formula cruda
[OK] Editar stock por PUT -> HTTP 400; stock sin cambios
[OK] Ajuste de inventario 3 -> 5 -> kardex con 1 movimiento
```

Verificación funcional en vivo con datos temporales:

```text
[OK] Login admin: HTTP 200
[OK] Crear producto temporal: id=3
[OK] Crear empleado temporal: id=3
[OK] Login empleado: HTTP 200
[OK] Empleado lista productos: HTTP 200
[OK] Empleado NO ve precioCompra (listado): campo ausente
[OK] Empleado NO ve precioCompra (detalle): campo ausente
[OK] Admin SI ve precioCompra: campo presente
[OK] Logout: HTTP 200
[OK] Token revocado tras logout: HTTP 401
[OK] Desactivar empleado: HTTP 200
[OK] Token rechazado tras desactivacion: HTTP 401
[OK] Login de usuario desactivado: HTTP 403
[OK] Sin token -> 401: HTTP 401
[OK] Token manipulado -> 401: HTTP 401
[OK] Eliminar producto temporal: HTTP 200
```

Estado final de la base: 1 administrador, 0 productos, 0 ventas. Los datos
temporales de la verificación fueron eliminados.

---

*Fin del informe.*
