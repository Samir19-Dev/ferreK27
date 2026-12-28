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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * FK27-18: la edicion de un producto no puede cambiar el stock directamente.
 * Los ajustes deben pasar por /api/inventario/ajuste para quedar en el kardex.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductoEdicionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void elStockSoloCambiaPorAjusteDeInventario() throws Exception {
        String adminToken = login("admin", "Admin123*");
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String codigo = "EDT-" + sufijo;

        MvcResult creado = mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson(codigo, "Producto edicion " + sufijo, 5)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(5))
                .andReturn();
        long productoId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        // Intentar cambiar el stock desde la edicion devuelve 400.
        mockMvc.perform(put("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson(codigo, "Producto editado " + sufijo, 9)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "El stock no se modifica desde la edicion del producto. Use un ajuste de inventario para mantener el kardex."));

        mockMvc.perform(get("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(5));

        // Editar datos maestros manteniendo el stock si funciona.
        mockMvc.perform(put("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson(codigo, "Producto editado " + sufijo, 5)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Producto editado " + sufijo))
                .andExpect(jsonPath("$.stock").value(5));

        mockMvc.perform(get("/api/inventario/kardex/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // El ajuste de inventario si cambia el stock y deja movimiento.
        mockMvc.perform(post("/api/inventario/ajuste")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productoId": %d, "nuevaCantidad": 9, "motivo": "Prueba de ajuste" }
                                """.formatted(productoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadAnterior").value(5))
                .andExpect(jsonPath("$.cantidadFinal").value(9));

        mockMvc.perform(get("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(9));

        mockMvc.perform(get("/api/inventario/kardex/" + productoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cantidadMovimiento").value(4));
    }

    private String productoJson(String codigo, String nombre, int stock) {
        return """
                {
                  "codigo": "%s",
                  "nombre": "%s",
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 10.00,
                  "precioVenta": 20.00,
                  "stock": %d,
                  "stockMinimo": 1,
                  "impuesto": 0,
                  "estado": true
                }
                """.formatted(codigo, nombre, stock);
    }

    private String login(String identificador, String contrasena) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "%s" }
                                """.formatted(identificador, contrasena)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }
}
