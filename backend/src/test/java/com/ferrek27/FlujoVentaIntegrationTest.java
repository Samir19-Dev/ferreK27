package com.ferrek27;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de humo de extremo a extremo: login, creacion de producto y empleado,
 * control de permisos, venta con descuento de stock, comprobante PDF y anulacion.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlujoVentaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void flujoCompletoDeAdministradorYEmpleado() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);

        // 1. Login del administrador inicial creado por DataInitializer
        String adminToken = login("admin", "Admin123*");

        // 2. El administrador crea un producto
        String codigo = "TEST-" + sufijo;
        MvcResult productoResult = mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "%s",
                                  "codigoBarras": "750%s",
                                  "nombre": "Martillo de prueba %s",
                                  "marca": "FerreK27",
                                  "unidadMedida": "UNIDAD",
                                  "precioCompra": 10.00,
                                  "precioVenta": 20.00,
                                  "stock": 10,
                                  "stockMinimo": 2,
                                  "impuesto": 0,
                                  "estado": true
                                }
                                """.formatted(codigo, sufijo, sufijo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.precioCompra").value(10.00))
                .andReturn();

        long productoId = objectMapper.readTree(productoResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. El administrador crea un empleado
        String usuarioEmpleado = "emp" + sufijo;
        MvcResult empleadoResult = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Empleado %s",
                                  "correo": "%s@ferrek27.com",
                                  "usuario": "%s",
                                  "contrasena": "Empleado123*",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(sufijo, usuarioEmpleado, usuarioEmpleado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))
                .andReturn();
        long empleadoId = objectMapper.readTree(empleadoResult.getResponse().getContentAsString())
                .get("id").asLong();

        // 4. El empleado inicia sesion y debe cambiar la contrasena inicial
        String empleadoToken = login(usuarioEmpleado, "Empleado123*");
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isForbidden());

        MvcResult cambio = mockMvc.perform(post("/api/auth/cambiar-contrasena")
                        .header("Authorization", "Bearer " + empleadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contrasenaActual": "Empleado123*",
                                  "contrasenaNueva": "Empleado456*"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.debeCambiarContrasena").value(false))
                .andReturn();
        empleadoToken = objectMapper.readTree(cambio.getResponse().getContentAsString())
                .get("token").asText();

        // 5. El empleado ya puede consultar productos, pero sin ver el costo
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precioCompra").doesNotExist());

        // 6. El empleado NO puede crear productos (seguridad en el backend)
        mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + empleadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "PROHIBIDO-%s",
                                  "nombre": "Producto no permitido",
                                  "precioCompra": 1,
                                  "precioVenta": 2,
                                  "stock": 1,
                                  "stockMinimo": 1
                                }
                                """.formatted(sufijo)))
                .andExpect(status().isForbidden());

        // 6. El empleado registra una venta en efectivo
        MvcResult ventaResult = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + empleadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteNombre": "Cliente de prueba",
                                  "metodoPago": "EFECTIVO",
                                  "montoRecibido": 50.00,
                                  "items": [ { "productoId": %d, "cantidad": 2 } ]
                                }
                                """.formatted(productoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"))
                .andExpect(jsonPath("$.total").value(40.00))
                .andExpect(jsonPath("$.cambio").value(10.00))
                .andReturn();

        JsonNode venta = objectMapper.readTree(ventaResult.getResponse().getContentAsString());
        long ventaId = venta.get("id").asLong();
        assertTrue(venta.get("numeroVenta").asText().startsWith("V-"));

        // 7. El stock se desconto automaticamente (10 - 2 = 8)
        mockMvc.perform(get("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(8));

        // 8. El empleado solo ve sus propias ventas
        mockMvc.perform(get("/api/ventas")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ventaId));

        // 9. El comprobante PDF se genera correctamente
        MvcResult pdf = mockMvc.perform(get("/api/ventas/" + ventaId + "/comprobante")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(pdf.getResponse().getContentAsByteArray().length > 500);
        assertEquals(MediaType.APPLICATION_PDF_VALUE, pdf.getResponse().getContentType());

        // 10. El administrador anula la venta y el stock regresa a 10
        mockMvc.perform(post("/api/ventas/" + ventaId + "/anular")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Prueba de anulacion\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        mockMvc.perform(get("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(10));

        // 11. El kardex registra la salida y la entrada por anulacion
        mockMvc.perform(get("/api/inventario/kardex/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 12. La auditoria del administrador se puede consultar sin errores de carga perezosa
        mockMvc.perform(get("/api/auditoria")
                        .param("limite", "20")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$[0].usuario").isNotEmpty());

        // 13. Sin token o con token manipulado la respuesta es 401
        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer token.invalido.falso"))
                .andExpect(status().isUnauthorized());

        // 14. El logout invalida el token del empleado
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleadoToken))
                .andExpect(status().isUnauthorized());

        // 15. Desactivar al empleado invalida su nuevo token
        String empleadoToken2 = login(usuarioEmpleado, "Empleado456*");
        mockMvc.perform(patch("/api/usuarios/" + empleadoId + "/estado")
                        .param("estado", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleadoToken2))
                .andExpect(status().isUnauthorized());
    }

    private String login(String identificador, String contrasena) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "%s" }
                                """.formatted(identificador, contrasena)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
