package mx.ellimoncito.exportacion;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public class PdfTabla {

    private static final Color VERDE = new Color(0x2f, 0x6b, 0x1f);
    private static final Color ENCABEZADO = new Color(0xed, 0xf0, 0xe3);
    private static final Color LINEA = new Color(0xc9, 0xd1, 0xb8);

    private final ByteArrayOutputStream salida = new ByteArrayOutputStream();
    private final Document documento;
    private final Font fuenteTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, VERDE);
    private final Font fuenteSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
    private final Font fuenteTexto = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
    private final Font fuenteCelda = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);
    private final Font fuenteEncabezado = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.BLACK);
    private boolean cerrado;

    public PdfTabla(String titulo, List<String> lineas, boolean horizontal) {
        documento = new Document(horizontal ? PageSize.A4.rotate() : PageSize.A4, 36, 36, 40, 40);
        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.addTitle(titulo);
            documento.addAuthor("El Limoncito");
            documento.add(new Paragraph("El Limoncito", fuenteTexto));
            documento.add(new Paragraph(titulo, fuenteTitulo));
            for (String linea : lineas) {
                documento.add(new Paragraph(linea, fuenteTexto));
            }
            documento.add(new Paragraph("Generado el " + java.time.LocalDateTime.now(java.time.ZoneId.of("America/Mexico_City"))
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), fuenteTexto));
            documento.add(new Paragraph(" ", fuenteTexto));
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo crear el PDF.", e);
        }
    }

    public PdfTabla seccion(String texto) {
        Paragraph parrafo = new Paragraph(texto, fuenteSeccion);
        parrafo.setSpacingBefore(10);
        parrafo.setSpacingAfter(4);
        agregar(parrafo);
        return this;
    }

    public PdfTabla texto(String texto) {
        agregar(new Paragraph(texto, fuenteTexto));
        return this;
    }

    public PdfTabla tabla(List<String> columnas, List<List<String>> filas, float[] anchos, boolean[] derecha) {
        PdfPTable tabla = new PdfPTable(columnas.size());
        tabla.setWidthPercentage(100);
        try {
            if (anchos != null) {
                tabla.setWidths(anchos);
            }
        } catch (DocumentException e) {
            throw new IllegalStateException("Anchos de columna inválidos.", e);
        }
        tabla.setHeaderRows(1);
        for (int i = 0; i < columnas.size(); i++) {
            PdfPCell celda = new PdfPCell(new Phrase(columnas.get(i), fuenteEncabezado));
            celda.setBackgroundColor(ENCABEZADO);
            celda.setBorderColor(LINEA);
            celda.setPadding(4);
            celda.setHorizontalAlignment(derecha != null && derecha[i] ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            tabla.addCell(celda);
        }
        for (List<String> fila : filas) {
            for (int i = 0; i < columnas.size(); i++) {
                String valor = i < fila.size() && fila.get(i) != null ? fila.get(i) : "";
                PdfPCell celda = new PdfPCell(new Phrase(valor, fuenteCelda));
                celda.setBorderColor(LINEA);
                celda.setBorder(Rectangle.BOTTOM);
                celda.setPadding(3.5f);
                celda.setHorizontalAlignment(derecha != null && derecha[i] ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                tabla.addCell(celda);
            }
        }
        if (filas.isEmpty()) {
            PdfPCell vacia = new PdfPCell(new Phrase("Sin registros.", fuenteCelda));
            vacia.setColspan(columnas.size());
            vacia.setPadding(6);
            vacia.setBorderColor(LINEA);
            tabla.addCell(vacia);
        }
        agregar(tabla);
        return this;
    }

    public byte[] generar() {
        if (!cerrado) {
            documento.close();
            cerrado = true;
        }
        return salida.toByteArray();
    }

    private void agregar(Element elemento) {
        try {
            documento.add(elemento);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo escribir el PDF.", e);
        }
    }

    public static List<String> fila(String... valores) {
        return new ArrayList<>(List.of(valores));
    }
}
