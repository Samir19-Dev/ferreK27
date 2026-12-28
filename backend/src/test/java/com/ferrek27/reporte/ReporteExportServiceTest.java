package com.ferrek27.reporte;

import com.ferrek27.reporte.service.ReporteExportService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica que las exportaciones CSV neutralicen la inyeccion de formulas
 * (FK27-09) sin romper los valores numericos.
 */
class ReporteExportServiceTest {

    private final ReporteExportService service = new ReporteExportService(null, null, null, null);

    @Test
    void neutralizaCeldasConFormula() {
        ReporteExportService.ExportData data = new ReporteExportService.ExportData(
                "Prueba",
                List.of("Valor"),
                List.of(
                        List.of("=2+2"),
                        List.of("+SUM(A1:A2)"),
                        List.of("-1+1"),
                        List.of("@cmd"),
                        List.of("\t=1+1"),
                        List.of("texto normal")));

        String csv = new String(service.csv(data), StandardCharsets.UTF_8);

        assertTrue(csv.contains("'=2+2"));
        assertTrue(csv.contains("'+SUM(A1:A2)"));
        assertTrue(csv.contains("'-1+1"));
        assertTrue(csv.contains("'@cmd"));
        assertTrue(csv.contains("'\t=1+1"));
        assertTrue(csv.contains("texto normal"));
    }

    @Test
    void conservaNumerosNegativosYEscapaSeparadores() {
        ReporteExportService.ExportData data = new ReporteExportService.ExportData(
                "Prueba",
                List.of("Valor"),
                List.of(
                        List.of("-10.50"),
                        List.of("a;b"),
                        List.of("c\"d")));

        String csv = new String(service.csv(data), StandardCharsets.UTF_8);

        assertTrue(csv.contains("-10.50"));
        assertFalse(csv.contains("'-10.50"));
        assertTrue(csv.contains("\"a;b\""));
        assertTrue(csv.contains("\"c\"\"d\""));
    }
}
