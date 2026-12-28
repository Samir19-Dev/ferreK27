package com.ferrek27;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * FK27-15: el nombre del archivo exportado no refleja parametros arbitrarios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReporteDescargaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void elNombreDelArchivoSeSanitizaYElReporteSeValida() throws Exception {
        String token = login();

        MvcResult descarga = mockMvc.perform(get("/api/reportes/export")
                        .param("reporte", "inventario")
                        .param("formato", "csv")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        String disposicion = descarga.getResponse().getHeader("Content-Disposition");
        assertTrue(disposicion.contains("reporte-inventario-"));
        assertTrue(disposicion.endsWith(".csv\"") || disposicion.contains(".csv"));
        assertFalse(disposicion.contains(".."));

        // Un reporte no soportado no se usa como nombre de archivo.
        mockMvc.perform(get("/api/reportes/export")
                        .param("reporte", "../../etc/passwd")
                        .param("formato", "csv")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identificador": "admin", "contrasena": "Admin123*" }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
