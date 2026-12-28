package com.ferrek27.venta.service;

import com.ferrek27.configuracion.entity.Configuracion;
import com.ferrek27.configuracion.service.ConfiguracionService;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.Venta;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class ComprobanteService {

    private final ConfiguracionService configuracionService;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] generar(Venta venta) {
        Configuracion config = configuracionService.obtenerEntidad();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        Document document = new Document(PageSize.A5, 24, 24, 24, 24);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titulo = new Font(Font.HELVETICA, 14, Font.BOLD);
            Font subtitulo = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 9);
            Font pequena = new Font(Font.HELVETICA, 7);

            Paragraph nombre = new Paragraph(config.getNombre() == null ? "FerreK27" : config.getNombre(), titulo);
            nombre.setAlignment(Element.ALIGN_CENTER);
            document.add(nombre);

            if (config.getNit() != null) {
                addCentered(document, "NIT: " + config.getNit(), pequena);
            }
            if (config.getDireccion() != null) {
                addCentered(document, config.getDireccion(), pequena);
            }
            if (config.getTelefono() != null) {
                addCentered(document, "Tel: " + config.getTelefono(), pequena);
            }

            document.add(new Paragraph(" "));
            addCentered(document, "COMPROBANTE DE VENTA", subtitulo);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("No. " + venta.getNumeroVenta(), normal));
            document.add(new Paragraph("Fecha: " + venta.getFechaVenta().format(FMT), normal));
            document.add(new Paragraph("Empleado: " + (venta.getUsuario() != null ? venta.getUsuario().getNombre() : ""), normal));
            document.add(new Paragraph("Cliente: " + (venta.getClienteNombre() == null ? "Consumidor final" : venta.getClienteNombre()), normal));
            document.add(new Paragraph("Metodo de pago: " + venta.getMetodoPago(), normal));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{4f, 1.2f, 1.8f, 2f});
            table.setWidthPercentage(100);
            addHeader(table, "Producto", subtitulo);
            addHeader(table, "Cant", subtitulo);
            addHeader(table, "P. Unit", subtitulo);
            addHeader(table, "Subtotal", subtitulo);

            for (DetalleVenta d : venta.getDetalles()) {
                addCell(table, d.getProducto().getNombre(), normal);
                addCell(table, String.valueOf(d.getCantidad()), normal);
                addCell(table, money(d.getPrecioUnitario()), normal);
                addCell(table, money(d.getSubtotal()), normal);
            }
            document.add(table);

            document.add(new Paragraph(" "));
            Paragraph totales = new Paragraph();
            totales.setAlignment(Element.ALIGN_RIGHT);
            totales.add(new Chunk("Subtotal: " + money(venta.getSubtotal()) + "\n", normal));
            totales.add(new Chunk("Impuesto: " + money(venta.getImpuesto()) + "\n", normal));
            totales.add(new Chunk("Descuento: " + money(venta.getDescuento()) + "\n", normal));
            totales.add(new Chunk("TOTAL: " + money(venta.getTotal()) + "\n", subtitulo));
            if (venta.getMontoRecibido() != null) {
                totales.add(new Chunk("Recibido: " + money(venta.getMontoRecibido()) + "\n", normal));
            }
            if (venta.getCambio() != null) {
                totales.add(new Chunk("Cambio: " + money(venta.getCambio()) + "\n", normal));
            }
            document.add(totales);

            document.add(new Paragraph(" "));
            String mensaje = config.getMensajeComprobante() == null
                    ? "Gracias por su compra" : config.getMensajeComprobante();
            addCentered(document, mensaje, pequena);
            if (venta.getEstado() != null && "ANULADA".equals(venta.getEstado().name())) {
                addCentered(document, "*** VENTA ANULADA ***", subtitulo);
            }

            document.close();
        } catch (DocumentException ex) {
            throw new RuntimeException("No fue posible generar el comprobante PDF", ex);
        }
        return out.toByteArray();
    }

    private void addCentered(Document document, String texto, Font font) throws DocumentException {
        Paragraph p = new Paragraph(texto, font);
        p.setAlignment(Element.ALIGN_CENTER);
        document.add(p);
    }

    private void addHeader(PdfPTable table, String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBackgroundColor(new Color(230, 230, 230));
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setPadding(3);
        table.addCell(cell);
    }

    private String money(BigDecimal valor) {
        return valor == null ? "0.00" : String.format("%,.2f", valor);
    }
}
