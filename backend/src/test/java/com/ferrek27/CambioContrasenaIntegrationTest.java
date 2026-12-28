package com.ferrek27;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O6: cambio de contrasena obligatorio en el primer acceso, politica de
 * contrasenas y revocacion de las sesiones previas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CambioContrasenaIntegrationTest {

    private static final String COOKIE = "ferrek27_refresh";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void bloqueaHastaCambiarLaContrasenaYValidaLaPolitica() throws Exception {
        String adminToken = login("admin", "Admin123*").token();
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String usuario = "cam" + sufijo;

        MvcResult creado = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Usuario cambio %s",
                                  "correo": "%s@ferrek27.com",
                                  "usuario": "%s",
                                  "contrasena": "Empleado123*",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(sufijo, usuario, usuario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.debeCambiarContrasena").value(true))
                .andReturn();
        long usuarioId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        Sesion empleado = login(usuario, "Empleado123*");
        assertTrue(empleado.debeCambiar(), "el login debe indicar el cambio pendiente");

        // Mientras el cambio este pendiente no se puede operar.
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleado.token()))
                .andExpect(status().isForbidden());

        // Contrasena actual incorrecta.
        cambiar(empleado.token(), "OtraClave123*", "NuevaClave123*")
                .andExpect(status().isBadRequest());

        // Nueva contrasena debil o igual a la actual.
        cambiar(empleado.token(), "Empleado123*", "corta1*")
                .andExpect(status().isBadRequest());
        cambiar(empleado.token(), "Empleado123*", "Empleado123*")
                .andExpect(status().isBadRequest());

        // Cambio correcto: devuelve tokens nuevos y desbloquea la cuenta.
        MvcResult cambio = cambiar(empleado.token(), "Empleado123*", "NuevaClave123*")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.debeCambiarContrasena").value(false))
                .andReturn();
        String tokenNuevo = objectMapper.readTree(cambio.getResponse().getContentAsString())
                .get("token").asText();
        String cookieNueva = valorCookie(cambio);
        assertNotNull(cookieNueva);
        assertNotEquals(empleado.refreshCookie(), cookieNueva, "el refresh token debe rotar");

        // El token y el refresh anteriores quedan revocados.
        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + empleado.token()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie(COOKIE, empleado.refreshCookie())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + tokenNuevo))
                .andExpect(status().isOk());

        // La contrasena anterior ya no sirve; la nueva entra sin bloqueo.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "Empleado123*" }
                                """.formatted(usuario)))
                .andExpect(status().isUnauthorized());
        Sesion renovada = login(usuario, "NuevaClave123*");
        assertFalse(renovada.debeCambiar());

        // Limpieza: desactivar el usuario de prueba para no dejar sesiones activas.
        mockMvc.perform(patch("/api/usuarios/" + usuarioId + "/estado")
                        .param("estado", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private ResultActions cambiar(String token, String actual, String nueva) throws Exception {
        return mockMvc.perform(post("/api/auth/cambiar-contrasena")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "contrasenaActual": "%s", "contrasenaNueva": "%s" }
                        """.formatted(actual, nueva)));
    }

    private Sesion login(String identificador, String contrasena) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "%s" }
                                """.formatted(identificador, contrasena)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return new Sesion(
                body.get("token").asText(),
                body.get("usuario").get("debeCambiarContrasena").asBoolean(),
                valorCookie(result));
    }

    private String valorCookie(MvcResult result) {
        String header = result.getResponse().getHeader("Set-Cookie");
        if (header == null) {
            return null;
        }
        String primera = header.split(";", 2)[0];
        int separador = primera.indexOf('=');
        return separador >= 0 ? primera.substring(separador + 1) : null;
    }

    private record Sesion(String token, boolean debeCambiar, String refreshCookie) {
    }
}
