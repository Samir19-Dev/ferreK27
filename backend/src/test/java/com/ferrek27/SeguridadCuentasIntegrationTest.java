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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de las defensas de cuenta: bloqueo temporal tras intentos fallidos
 * y proteccion del ultimo administrador activo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadCuentasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void bloqueaLaCuentaTrasCincoIntentosFallidos() throws Exception {
        String adminToken = login("admin", "Admin123*");
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String usuario = "blq" + sufijo;

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Empleado bloqueo %s",
                                  "correo": "%s@ferrek27.com",
                                  "usuario": "%s",
                                  "contrasena": "Empleado123*",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(sufijo, usuario, usuario)))
                .andExpect(status().isOk());

        for (int intento = 1; intento <= 5; intento++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "identificador": "%s", "contrasena": "Incorrecta123*" }
                                    """.formatted(usuario)))
                    .andExpect(status().isUnauthorized());
        }

        // Aunque la contrasena sea correcta, la cuenta sigue bloqueada.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "Empleado123*" }
                                """.formatted(usuario)))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void noPermiteDejarElSistemaSinAdministradoresActivos() throws Exception {
        String adminToken = login("admin", "Admin123*");

        MvcResult perfil = mockMvc.perform(get("/api/auth/perfil")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode admin = objectMapper.readTree(perfil.getResponse().getContentAsString());
        long adminId = admin.get("id").asLong();

        // No se puede desactivar al unico administrador.
        mockMvc.perform(patch("/api/usuarios/" + adminId + "/estado")
                        .param("estado", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No se puede dejar el sistema sin administradores activos"));

        // Tampoco se puede degradar su rol a EMPLEADO.
        mockMvc.perform(put("/api/usuarios/" + adminId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "correo": "%s",
                                  "usuario": "%s",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(
                                admin.get("nombre").asText(),
                                admin.get("correo").asText(),
                                admin.get("usuario").asText())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No se puede dejar el sistema sin administradores activos"));
    }

    @Test
    void swaggerYOpenApiDeshabilitadosDevuelven404() throws Exception {
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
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
