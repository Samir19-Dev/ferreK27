package com.ferrek27.reporte.service;

import com.ferrek27.compra.entity.Compra;
import com.ferrek27.compra.repository.CompraRepository;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.Venta;
import com.ferrek27.venta.repository.VentaRepository;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ReporteExportService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Numero simple: no se neutraliza para no convertir montos negativos en texto. */
    private static final Pattern NUMERO = Pattern.compile("^-?\\d+(\\.\\d+)?$");

    private final ReporteService reporteService;
    private final VentaRepository ventaRepository;
    private final CompraRepository compraRepository;
    private final ProductoRepository productoRepository;

    public record ExportData(String titulo, List<String> headers, List<List<String>> rows) {
    }

    @Transactional(readOnly = true)
    public ExportData construir(String reporte, LocalDateTime desde, LocalDateTime hasta) {
        ReporteService.Rango r = reporteService.rango(desde, hasta);
        return switch (reporte) {
            case "ventas" -> ventas(r);
            case "ventas-por-dia" -> ventasPorDia(desde, hasta);
            case "ventas-por-mes" -> ventasPorMes(desde, hasta);
            case "productos-mas-vendidos" -> productosMasVendidos();
            case "inventario" -> inventario();
            case "stock-bajo" -> stockBajo();
            case "ventas-por-empleado" -> ventasPorEmpleado(desde, hasta);
            case "ganancias" -> ganancias(desde, hasta);
            case "compras-por-proveedor" -> comprasPorProveedor();
            default -> throw new IllegalArgumentException("Reporte no soportado: " + reporte);
        };
    }

    private ExportData ventas(ReporteService.Rango r) {
        List<List<String>> rows = new ArrayList<>();
        for (Venta v : ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(r.desde(), r.hasta())) {
            rows.add(List.of(
                    v.getFechaVenta().format(FECHA),
                    v.getNumeroVenta(),
                    v.getUsuario().getNombre(),
                    v.getClienteNombre() == null ? "Consumidor final" : v.getClienteNombre(),
                    v.getMetodoPago().name(),
                    v.getEstado().name(),
                    money(v.getSubtotal()),
                    money(v.getImpuesto()),
                    money(v.getDescuento()),
                    money(v.getTotal())));
        }
        return new ExportData("Reporte de ventas",
                List.of("Fecha", "Numero", "Empleado", "Cliente", "Metodo pago", "Estado", "Subtotal", "Impuesto", "Descuento", "Total"),
                rows);
    }

    private ExportData ventasPorDia(LocalDateTime desde, LocalDateTime hasta) {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reporteService.ventasPorDia(desde, hasta)) {
            rows.add(List.of(String.valueOf(m.get("fecha")), String.valueOf(m.get("cantidad")), money((BigDecimal) m.get("total"))));
        }
        return new ExportData("Ventas por dia", List.of("Fecha", "Cantidad", "Total"), rows);
    }

    private ExportData ventasPorMes(LocalDateTime desde, LocalDateTime hasta) {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reporteService.ventasPorMes(desde, hasta)) {
            rows.add(List.of(String.valueOf(m.get("periodo")), String.valueOf(m.get("cantidad")),
                    money((BigDecimal) m.get("total"))));
        }
        return new ExportData("Ventas por mes", List.of("Periodo", "Cantidad", "Total"), rows);
    }

    private ExportData productosMasVendidos() {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reporteService.productosMasVendidos()) {
            rows.add(List.of(String.valueOf(m.get("codigo")), String.valueOf(m.get("nombre")),
                    String.valueOf(m.get("cantidad")), money((BigDecimal) m.get("total"))));
        }
        return new ExportData("Productos mas vendidos", List.of("Codigo", "Producto", "Cantidad", "Total"), rows);
    }

    private ExportData inventario() {
        List<List<String>> rows = new ArrayList<>();
        for (Producto p : productoRepository.findAllByOrderByNombreAsc()) {
            rows.add(List.of(p.getCodigo(), p.getNombre(),
                    p.getCategoria() != null ? p.getCategoria().getNombre() : "",
                    p.getMarca() == null ? "" : p.getMarca(),
                    String.valueOf(p.getStock()), String.valueOf(p.getStockMinimo()),
                    money(p.getPrecioCompra()), money(p.getPrecioVenta()),
                    money(p.getPrecioCompra().multiply(BigDecimal.valueOf(p.getStock()))),
                    Boolean.TRUE.equals(p.getEstado()) ? "ACTIVO" : "INACTIVO"));
        }
        return new ExportData("Inventario actual",
                List.of("Codigo", "Producto", "Categoria", "Marca", "Stock", "Stock minimo", "Precio compra", "Precio venta", "Valor inventario", "Estado"),
                rows);
    }

    private ExportData stockBajo() {
        List<List<String>> rows = new ArrayList<>();
        for (Producto p : productoRepository.findStockBajo()) {
            rows.add(List.of(p.getCodigo(), p.getNombre(), String.valueOf(p.getStock()),
                    String.valueOf(p.getStockMinimo()), money(p.getPrecioVenta())));
        }
        return new ExportData("Productos con stock bajo",
                List.of("Codigo", "Producto", "Stock", "Stock minimo", "Precio venta"), rows);
    }

    private ExportData ventasPorEmpleado(LocalDateTime desde, LocalDateTime hasta) {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reporteService.ventasPorEmpleado(desde, hasta)) {
            rows.add(List.of(String.valueOf(m.get("empleado")), String.valueOf(m.get("cantidad")),
                    money((BigDecimal) m.get("total"))));
        }
        return new ExportData("Ventas por empleado", List.of("Empleado", "Cantidad", "Total"), rows);
    }

    private ExportData ganancias(LocalDateTime desde, LocalDateTime hasta) {
        Map<String, Object> m = reporteService.ganancias(desde, hasta);
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("Total ventas", money((BigDecimal) m.get("totalVentas"))));
        rows.add(List.of("Ganancia estimada", money((BigDecimal) m.get("gananciaEstimada"))));
        rows.add(List.of("Margen (%)", money((BigDecimal) m.get("margen"))));
        return new ExportData("Ganancia estimada", List.of("Concepto", "Valor"), rows);
    }

    private ExportData comprasPorProveedor() {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reporteService.comprasPorProveedor()) {
            rows.add(List.of(String.valueOf(m.get("proveedor")), String.valueOf(m.get("compras")),
                    money((BigDecimal) m.get("total"))));
        }
        return new ExportData("Compras por proveedor", List.of("Proveedor", "Compras", "Total"), rows);
    }

    public byte[] csv(ExportData data) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        List<String> headers = data.headers().stream().map(this::celdaCsv).toList();
        sb.append(String.join(";", headers)).append("\r\n");
        for (List<String> row : data.rows()) {
            List<String> escaped = row.stream().map(this::celdaCsv).toList();
            sb.append(String.join(";", escaped)).append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Neutraliza la inyeccion de formulas en CSV. Una celda que empiece por
     * =, +, -, @, tabulador o retorno de carro se prefija con apostrofo para
     * que Excel/LibreOffice la traten como texto. Los numeros simples se
     * conservan sin cambios.
     */
    private String celdaCsv(String valor) {
        if (valor == null) {
            return "";
        }
        String v = valor;
        if (!v.isEmpty()) {
            char primero = v.charAt(0);
            boolean peligroso = primero == '=' || primero == '+' || primero == '-'
                    || primero == '@' || primero == '\t' || primero == '\r';
            if (peligroso && !NUMERO.matcher(v).matches()) {
                v = "'" + v;
            }
        }
        v = v.replace("\"", "\"\"");
        return (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r"))
                ? "\"" + v + "\"" : v;
    }

    public byte[] pdf(ExportData data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(data.headers().size() > 6 ? PageSize.A4.rotate() : PageSize.A4, 30, 30, 30, 30);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titulo = new Font(Font.HELVETICA, 15, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 8);
            Font header = new Font(Font.HELVETICA, 8, Font.BOLD);

            Paragraph p = new Paragraph(data.titulo(), titulo);
            p.setAlignment(Element.ALIGN_CENTER);
            document.add(p);
            Paragraph sub = new Paragraph("Generado: " + LocalDateTime.now().format(FECHA), normal);
            sub.setAlignment(Element.ALIGN_CENTER);
            document.add(sub);
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(data.headers().size());
            table.setWidthPercentage(100);
            for (String h : data.headers()) {
                PdfPCell cell = new PdfPCell(new Phrase(h, header));
                cell.setBackgroundColor(new Color(225, 225, 225));
                cell.setPadding(3);
                table.addCell(cell);
            }
            for (List<String> row : data.rows()) {
                for (String value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value, normal));
                    cell.setPadding(2);
                    table.addCell(cell);
                }
            }
            document.add(table);
            document.close();
        } catch (DocumentException ex) {
            throw new RuntimeException("No fue posible generar el PDF", ex);
        }
        return out.toByteArray();
    }

    public byte[] xlsx(ExportData data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Reporte");
            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            for (int i = 0; i < data.headers().size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(data.headers().get(i));
                cell.setCellStyle(headerStyle);
            }

            int index = 1;
            for (List<String> row : data.rows()) {
                org.apache.poi.ss.usermodel.Row excelRow = sheet.createRow(index++);
                for (int i = 0; i < row.size(); i++) {
                    excelRow.createCell(i).setCellValue(row.get(i) == null ? "" : row.get(i));
                }
            }
            for (int i = 0; i < data.headers().size(); i++) {
                sheet.autoSizeColumn(i);
                if (sheet.getColumnWidth(i) > 15000) {
                    sheet.setColumnWidth(i, 15000);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("No fue posible generar el Excel", ex);
        }
    }

    private String money(BigDecimal valor) {
        return valor == null ? "0.00" : String.format(Locale.US, "%.2f", valor);
    }
}
