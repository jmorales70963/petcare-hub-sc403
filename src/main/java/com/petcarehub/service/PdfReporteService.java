package com.petcarehub.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.petcarehub.domain.ItemCarrito;
import com.petcarehub.domain.Producto;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class PdfReporteService {

    private static final Color COLOR_PETROLEO = new Color(27, 73, 101);
    private static final Color COLOR_CORAL = new Color(231, 111, 81);
    private static final Color COLOR_FILA_SUAVE = new Color(248, 250, 252);
    private static final Color COLOR_ROJO = new Color(185, 28, 28);

    public byte[] generarFacturaCompra(
            List<ItemCarrito> items,
            Number total,
            Number iva,
            String numeroOrden,
            String metodoPago,
            String cliente) {

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 36, 36, 40, 40);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font tituloFont = new Font(Font.HELVETICA, 20, Font.BOLD, COLOR_PETROLEO);
            Font subtituloFont = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
            Font negritaFont = new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK);
            Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK);
            Font headerTablaFont = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
            Font totalFont = new Font(Font.HELVETICA, 12, Font.BOLD, COLOR_CORAL);

            // Encabezado
            Paragraph titulo = new Paragraph("PetCare Hub - Comprobante de Orden", tituloFont);
            titulo.setAlignment(Element.ALIGN_LEFT);
            document.add(titulo);

            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            Paragraph infoEmpresa = new Paragraph(
                    "Plataforma de Productos y Servicios Veterinarios | San Jose, Costa Rica\n"
                    + "Documento: " + numeroOrden + "  |  Fecha: " + fecha + "\n"
                    + "Cliente: " + cliente + "  |  Metodo de pago: " + metodoPago,
                    subtituloFont);
            infoEmpresa.setSpacingAfter(16);
            document.add(infoEmpresa);

            // Tabla de productos
            PdfPTable tabla = new PdfPTable(4);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{4.2f, 1.3f, 2.0f, 2.2f});

            String[] encabezados = {"Producto", "Cant.", "Precio Unit.", "Subtotal"};
            for (String h : encabezados) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerTablaFont));
                cell.setBackgroundColor(COLOR_PETROLEO);
                cell.setPadding(8);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                tabla.addCell(cell);
            }

            boolean par = false;
            for (ItemCarrito item : items) {
                Color bg = par ? COLOR_FILA_SUAVE : Color.WHITE;
                par = !par;

                String nombreProd = item.getProducto().getNombre()
                        + (item.getProducto().getMarca() != null ? " (" + item.getProducto().getMarca() + ")" : "");

                tabla.addCell(crearCelda(nombreProd, normalFont, bg, Element.ALIGN_LEFT));
                tabla.addCell(crearCelda(String.valueOf(item.getCantidad()), normalFont, bg, Element.ALIGN_CENTER));
                tabla.addCell(crearCelda(formatearMoneda(item.getProducto().getPrecio()), normalFont, bg, Element.ALIGN_RIGHT));
                tabla.addCell(crearCelda(formatearMoneda(item.getSubtotal()), negritaFont, bg, Element.ALIGN_RIGHT));
            }

            document.add(tabla);
            document.add(Chunk.NEWLINE);

            // Totales
            PdfPTable resumen = new PdfPTable(2);
            resumen.setWidthPercentage(45);
            resumen.setHorizontalAlignment(Element.ALIGN_RIGHT);

            resumen.addCell(crearCeldaSinBorde("Envio:", normalFont, Element.ALIGN_LEFT));
            resumen.addCell(crearCeldaSinBorde("Gratis", normalFont, Element.ALIGN_RIGHT));

            resumen.addCell(crearCeldaSinBorde("IVA incluido (13%):", normalFont, Element.ALIGN_LEFT));
            resumen.addCell(crearCeldaSinBorde(formatearMoneda(iva), normalFont, Element.ALIGN_RIGHT));

            resumen.addCell(crearCeldaSinBorde("TOTAL A PAGAR:", totalFont, Element.ALIGN_LEFT));
            resumen.addCell(crearCeldaSinBorde(formatearMoneda(total), totalFont, Element.ALIGN_RIGHT));

            document.add(resumen);

            Paragraph pie = new Paragraph(
                    "\nGracias por confiar en PetCare Hub. Este documento respalda su transaccion registrada en el sistema.",
                    subtituloFont);
            pie.setSpacingBefore(20);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar el comprobante PDF", e);
        }

        return baos.toByteArray();
    }

    public byte[] generarReporteInventario(List<Producto> productos) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER.rotate(), 30, 30, 36, 36);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font tituloFont = new Font(Font.HELVETICA, 18, Font.BOLD, COLOR_PETROLEO);
            Font subtituloFont = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font normalFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
            Font alertaFont = new Font(Font.HELVETICA, 9, Font.BOLD, COLOR_ROJO);

            document.add(new Paragraph("PetCare Hub - Reporte Ejecutivo de Inventario", tituloFont));
            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            Paragraph meta = new Paragraph("Generado el: " + fecha + "  |  Total de SKU registrados: " + productos.size(), subtituloFont);
            meta.setSpacingAfter(14);
            document.add(meta);

            PdfPTable tabla = new PdfPTable(6);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{1.5f, 3.5f, 2.0f, 1.8f, 1.2f, 1.5f});

            String[] headers = {"SKU", "Producto", "Marca", "Precio", "Stock", "Estado"};
            for (String h : headers) {
                PdfPCell c = new PdfPCell(new Phrase(h, headerFont));
                c.setBackgroundColor(COLOR_PETROLEO);
                c.setPadding(7);
                c.setHorizontalAlignment(Element.ALIGN_CENTER);
                tabla.addCell(c);
            }

            boolean par = false;
            for (Producto p : productos) {
                Color bg = par ? COLOR_FILA_SUAVE : Color.WHITE;
                par = !par;
                boolean critico = p.getExistencias() <= 5;

                tabla.addCell(crearCelda(p.getSku() != null ? p.getSku() : "-", normalFont, bg, Element.ALIGN_CENTER));
                tabla.addCell(crearCelda(p.getNombre(), normalFont, bg, Element.ALIGN_LEFT));
                tabla.addCell(crearCelda(p.getMarca() != null ? p.getMarca() : "-", normalFont, bg, Element.ALIGN_LEFT));
                tabla.addCell(crearCelda(formatearMoneda(p.getPrecio()), normalFont, bg, Element.ALIGN_RIGHT));
                tabla.addCell(crearCelda(String.valueOf(p.getExistencias()), critico ? alertaFont : normalFont, bg, Element.ALIGN_CENTER));
                tabla.addCell(crearCelda(critico ? "STOCK CRITICO" : "Normal", critico ? alertaFont : normalFont, bg, Element.ALIGN_CENTER));
            }

            document.add(tabla);
            document.close();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar reporte de inventario PDF", e);
        }

        return baos.toByteArray();
    }

    private PdfPCell crearCelda(String texto, Font font, Color bg, int alineacion) {
        PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(6);
        cell.setHorizontalAlignment(alineacion);
        cell.setBorderColor(new Color(226, 232, 240));
        return cell;
    }

    private PdfPCell crearCeldaSinBorde(String texto, Font font, int alineacion) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPadding(4);
        cell.setHorizontalAlignment(alineacion);
        return cell;
    }

    private String formatearMoneda(Number monto) {
        if (monto == null) {
            return "CRC 0";
        }
        return String.format(Locale.US, "CRC %,.0f", monto.doubleValue());
    }
}
