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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * FK27-14: access token corto con refresh token rotativo en cookie HttpOnly.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RefreshTokenIntegrationTest {

    private static final String COOKIE = "ferrek27_refresh";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginEntregaCookieSeguraYElRefreshRotaElToken() throws Exception {
        MvcResult login = loginResult("admin", "Admin123*");
        String setCookie = login.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains(COOKIE + "="));
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Strict"));
        assertTrue(setCookie.contains("Path=/api/auth"));

        String cookie1 = valorCookie(login);
        MvcResult refresh = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie(COOKIE, cookie1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.usuario").value("admin"))
                .andReturn();

        String cookie2 = valorCookie(refresh);
        assertNotNull(cookie2);
        assertNotEquals(cookie1, cookie2, "el refresh token debe rotar en cada uso");

        // Reusar el token anterior invalida toda la familia.
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie(COOKIE, cookie1)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie(COOKIE, cookie2)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidaElRefreshToken() throws Exception {
        MvcResult login = loginResult("admin", "Admin123*");
        String cookie = valorCookie(login);

        mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, cookie)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie(COOKIE, cookie)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cambioDeContrasenaRevocaLosRefreshTokens() throws Exception {
        String adminToken = loginResult("admin", "Admin123*")
                .getResponse().getContentAsString();
        String token = objectMapper.readTree(adminToken).get("token").asText();

        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String usuario = "ref" + sufijo;
        String correo = usuario + "@ferrek27.com";
        MvcResult creado = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Usuario Refresh %s",
                                  "correo": "%s",
                                  "usuario": "%s",
                                  "contrasena": "Secreta123*",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(sufijo, correo, usuario)))
                .andExpect(status().isOk())
                .andReturn();
        long usuarioId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        MvcResult loginEmpleado = loginResult(usuario, "Secreta123*");
        String refreshEmpleado = valorCookie(loginEmpleado);

        mockMvc.perform(put("/api/usuarios/" + usuarioId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Usuario Refresh %s",
                                  "correo": "%s",
                                  "usuario": "%s",
                                  "contrasena": "NuevaClave123*",
                                  "rol": "EMPLEADO",
                                  "estado": true
                                }
                                """.formatted(sufijo, correo, usuario)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie(COOKIE, refreshEmpleado)))
                .andExpect(status().isUnauthorized());
    }

    private MvcResult loginResult(String identificador, String contrasena) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "%s", "contrasena": "%s" }
                                """.formatted(identificador, contrasena)))
                .andExpect(status().isOk())
                .andReturn();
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
}
