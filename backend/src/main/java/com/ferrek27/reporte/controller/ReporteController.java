package com.ferrek27.reporte.controller;

import com.ferrek27.reporte.service.ReporteExportService;
import com.ferrek27.reporte.service.ReporteService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@Tag(name = "Reportes")
@PreAuthorize("hasRole('ADMIN')")
public class ReporteController {

    private final ReporteService reporteService;
    private final ReporteExportService exportService;

    @GetMapping("/resumen")
    public Map<String, Object> resumen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return reporteService.resumen(desde, hasta);
    }

    @GetMapping("/ventas-por-dia")
    public List<Map<String, Object>> ventasPorDia(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return reporteService.ventasPorDia(desde, hasta);
    }

    @GetMapping("/ventas-por-mes")
    public List<Map<String, Object>> ventasPorMes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return reporteService.ventasPorMes(desde, hasta);
    }

    @GetMapping("/productos-mas-vendidos")
    public List<Map<String, Object>> productosMasVendidos() {
        return reporteService.productosMasVendidos();
    }

    @GetMapping("/inventario")
    public List<Map<String, Object>> inventario() {
        return reporteService.inventario();
    }

    @GetMapping("/stock-bajo")
    public List<Map<String, Object>> stockBajo() {
        return reporteService.stockBajo();
    }

    @GetMapping("/ventas-por-empleado")
    public List<Map<String, Object>> ventasPorEmpleado(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return reporteService.ventasPorEmpleado(desde, hasta);
    }

    @GetMapping("/ganancias")
    public Map<String, Object> ganancias(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return reporteService.ganancias(desde, hasta);
    }

    @GetMapping("/compras-por-proveedor")
    public List<Map<String, Object>> comprasPorProveedor() {
        return reporteService.comprasPorProveedor();
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportar(
            @RequestParam String reporte,
            @RequestParam(defaultValue = "csv") String formato,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {

        ReporteExportService.ExportData data = exportService.construir(reporte, desde, hasta);
        byte[] contenido;
        String extension;
        MediaType mediaType;

        switch (formato.toLowerCase()) {
            case "pdf" -> {
                contenido = exportService.pdf(data);
                extension = "pdf";
                mediaType = MediaType.APPLICATION_PDF;
            }
            case "xlsx", "excel" -> {
                contenido = exportService.xlsx(data);
                extension = "xlsx";
                mediaType = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            }
            default -> {
                contenido = exportService.csv(data);
                extension = "csv";
                mediaType = MediaType.parseMediaType("text/csv;charset=UTF-8");
            }
        }

        String nombreSeguro = reporte.replaceAll("[^A-Za-z0-9_-]", "_");
        if (nombreSeguro.isBlank()) {
            nombreSeguro = "reporte";
        }
        String archivo = "reporte-" + nombreSeguro + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "." + extension;
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(archivo, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .contentType(mediaType)
                .body(contenido);
    }
}
