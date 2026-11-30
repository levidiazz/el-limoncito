package mx.ellimoncito.exportacion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class XlsxEscritor {

    private record Hoja(String nombre, List<String> columnas, List<List<Object>> filas) {
    }

    private final List<Hoja> hojas = new ArrayList<>();

    public XlsxEscritor hoja(String nombre, List<String> columnas, List<List<Object>> filas) {
        String limpio = nombre.replaceAll("[\\\\/?*\\[\\]:]", " ");
        if (limpio.length() > 31) {
            limpio = limpio.substring(0, 31);
        }
        hojas.add(new Hoja(limpio, columnas, filas));
        return this;
    }

    public byte[] generar() {
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
                escribir(zip, "[Content_Types].xml", tiposDeContenido());
                escribir(zip, "_rels/.rels", relacionesRaiz());
                escribir(zip, "xl/workbook.xml", libro());
                escribir(zip, "xl/_rels/workbook.xml.rels", relacionesLibro());
                escribir(zip, "xl/styles.xml", estilos());
                for (int i = 0; i < hojas.size(); i++) {
                    escribir(zip, "xl/worksheets/sheet" + (i + 1) + ".xml", hoja(hojas.get(i)));
                }
            }
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el archivo de Excel.", e);
        }
    }

    private void escribir(ZipOutputStream zip, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String tiposDeContenido() {
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        for (int i = 0; i < hojas.size(); i++) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet").append(i + 1)
                    .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        return sb.append("</Types>").toString();
    }

    private String relacionesRaiz() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private String libro() {
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        for (int i = 0; i < hojas.size(); i++) {
            sb.append("<sheet name=\"").append(xml(hojas.get(i).nombre())).append("\" sheetId=\"").append(i + 1)
                    .append("\" r:id=\"rId").append(i + 1).append("\"/>");
        }
        return sb.append("</sheets></workbook>").toString();
    }

    private String relacionesLibro() {
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 0; i < hojas.size(); i++) {
            sb.append("<Relationship Id=\"rId").append(i + 1)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(i + 1).append(".xml\"/>");
        }
        sb.append("<Relationship Id=\"rId").append(hojas.size() + 1)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        return sb.append("</Relationships>").toString();
    }

    private String estilos() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFEDF0E3\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"3\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
                + "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/></cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }

    private String hoja(Hoja hoja) {
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<cols>");
        for (int i = 0; i < hoja.columnas().size(); i++) {
            sb.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1).append("\" width=\"")
                    .append(anchoDe(hoja, i)).append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols><sheetData>");
        sb.append("<row r=\"1\">");
        for (int i = 0; i < hoja.columnas().size(); i++) {
            sb.append(celdaTexto(i, 1, hoja.columnas().get(i), 1));
        }
        sb.append("</row>");
        int numeroFila = 2;
        for (List<Object> fila : hoja.filas()) {
            sb.append("<row r=\"").append(numeroFila).append("\">");
            for (int i = 0; i < hoja.columnas().size(); i++) {
                Object valor = i < fila.size() ? fila.get(i) : null;
                if (valor instanceof BigDecimal || valor instanceof Double || valor instanceof Float) {
                    sb.append("<c r=\"").append(referencia(i, numeroFila)).append("\" s=\"2\"><v>")
                            .append(new BigDecimal(valor.toString()).toPlainString()).append("</v></c>");
                } else if (valor instanceof Number) {
                    sb.append("<c r=\"").append(referencia(i, numeroFila)).append("\"><v>").append(valor).append("</v></c>");
                } else if (valor != null) {
                    sb.append(celdaTexto(i, numeroFila, valor.toString(), 0));
                }
            }
            sb.append("</row>");
            numeroFila++;
        }
        return sb.append("</sheetData></worksheet>").toString();
    }

    private int anchoDe(Hoja hoja, int columna) {
        int ancho = hoja.columnas().get(columna).length();
        for (List<Object> fila : hoja.filas()) {
            if (columna < fila.size() && fila.get(columna) != null) {
                ancho = Math.max(ancho, fila.get(columna).toString().length());
            }
        }
        return Math.min(Math.max(ancho + 3, 10), 60);
    }

    private String celdaTexto(int columna, int fila, String texto, int estilo) {
        return "<c r=\"" + referencia(columna, fila) + "\" t=\"inlineStr\"" + (estilo > 0 ? " s=\"" + estilo + "\"" : "")
                + "><is><t xml:space=\"preserve\">" + xml(texto) + "</t></is></c>";
    }

    private String referencia(int columna, int fila) {
        StringBuilder letras = new StringBuilder();
        int n = columna;
        do {
            letras.insert(0, (char) ('A' + n % 26));
            n = n / 26 - 1;
        } while (n >= 0);
        return letras.toString() + fila;
    }

    private String xml(String texto) {
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> {
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
