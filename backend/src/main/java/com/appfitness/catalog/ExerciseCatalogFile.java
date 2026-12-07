package com.appfitness.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Lee el catálogo de ejercicios de un archivo XLSX (columnas «Ejercicio» y «Video Tutorial»), solo lectura y sin
 * dependencias nuevas. Solo usa la primera hoja y las dos primeras columnas: no lee comentarios ni autores.
 * Reglas: se recortan los espacios de los extremos del nombre (los internos se conservan); los nombres repetidos se
 * unifican conservando la URL disponible; las URL que no cumplen {@link TutorialUrls} se descartan y se informan;
 * no se fusionan nombres parecidos ni se inventa nada.
 */
public final class ExerciseCatalogFile {
    public record Entry(String name, String tutorialUrl) {}

    public record Duplicate(String name, List<Integer> rows, String resolution) {}

    public record Rejected(int row, String name, String reason) {}

    public record Result(String sha256, int rowsRead, List<Entry> entries, List<Duplicate> duplicates, List<Rejected> rejected) {
        public long withTutorial() { return entries.stream().filter(e -> e.tutorialUrl() != null).count(); }
    }

    private ExerciseCatalogFile() {}

    public static Result read(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        Map<String, byte[]> parts = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new java.io.ByteArrayInputStream(bytes))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.getName().equals("xl/sharedStrings.xml") || e.getName().equals("xl/worksheets/sheet1.xml")) {
                    parts.put(e.getName(), zip.readAllBytes());
                }
            }
        }
        if (!parts.containsKey("xl/worksheets/sheet1.xml")) throw new IOException("El archivo no tiene la hoja esperada");
        List<String> shared = new ArrayList<>();
        if (parts.containsKey("xl/sharedStrings.xml")) {
            NodeList si = parse(parts.get("xl/sharedStrings.xml")).getElementsByTagNameNS("*", "si");
            for (int i = 0; i < si.getLength(); i++) {
                StringBuilder sb = new StringBuilder();
                NodeList t = ((Element) si.item(i)).getElementsByTagNameNS("*", "t");
                for (int j = 0; j < t.getLength(); j++) sb.append(t.item(j).getTextContent());
                shared.add(sb.toString());
            }
        }
        List<int[]> order = new ArrayList<>();
        List<String[]> rows = new ArrayList<>();
        NodeList rowNodes = parse(parts.get("xl/worksheets/sheet1.xml")).getElementsByTagNameNS("*", "row");
        Pattern ref = Pattern.compile("([A-Z]+)(\\d+)");
        for (int i = 0; i < rowNodes.getLength(); i++) {
            Element row = (Element) rowNodes.item(i);
            String[] values = {"", ""};
            NodeList cells = row.getElementsByTagNameNS("*", "c");
            for (int j = 0; j < cells.getLength(); j++) {
                Element c = (Element) cells.item(j);
                Matcher m = ref.matcher(c.getAttribute("r"));
                if (!m.matches()) continue;
                int col = m.group(1).equals("A") ? 0 : m.group(1).equals("B") ? 1 : -1;
                if (col < 0) continue;
                values[col] = cellValue(c, shared);
            }
            order.add(new int[]{Integer.parseInt(row.getAttribute("r"))});
            rows.add(values);
        }
        if (rows.isEmpty() || !rows.get(0)[0].strip().equalsIgnoreCase("Ejercicio") || !rows.get(0)[1].strip().equalsIgnoreCase("Video Tutorial")) {
            throw new IOException("Cabecera inesperada: se esperaban las columnas «Ejercicio» y «Video Tutorial»");
        }
        Map<String, String> urls = new LinkedHashMap<>();
        Map<String, List<Integer>> seen = new LinkedHashMap<>();
        List<Rejected> rejected = new ArrayList<>();
        int read = 0;
        for (int i = 1; i < rows.size(); i++) {
            int rowNumber = order.get(i)[0];
            String name = rows.get(i)[0].strip();
            String url = rows.get(i)[1].strip();
            if (name.isEmpty() && url.isEmpty()) continue;
            read++;
            if (name.isEmpty()) {
                rejected.add(new Rejected(rowNumber, "", "fila con URL y sin nombre"));
                continue;
            }
            if (name.length() > 120) {
                rejected.add(new Rejected(rowNumber, name.substring(0, 40), "nombre de más de 120 caracteres"));
                continue;
            }
            String valid = null;
            if (!url.isEmpty()) {
                if (TutorialUrls.isAllowed(url)) valid = url;
                else rejected.add(new Rejected(rowNumber, name, "URL no permitida (solo HTTPS de YouTube); el ejercicio se importa sin tutorial"));
            }
            seen.computeIfAbsent(name, k -> new ArrayList<>()).add(rowNumber);
            String previous = urls.get(name);
            if (!urls.containsKey(name) || (previous == null && valid != null)) urls.put(name, valid);
        }
        List<Duplicate> duplicates = new ArrayList<>();
        seen.forEach((name, where) -> {
            if (where.size() > 1) {
                duplicates.add(new Duplicate(name, where, urls.get(name) == null ? "unificado; ninguna fila tiene URL válida"
                        : "unificado; se conserva la URL disponible"));
            }
        });
        List<Entry> entries = new ArrayList<>();
        urls.forEach((n, u) -> entries.add(new Entry(n, u)));
        return new Result(sha256(bytes), read, List.copyOf(entries), List.copyOf(duplicates), List.copyOf(rejected));
    }

    private static String cellValue(Element c, List<String> shared) {
        String type = c.getAttribute("t");
        NodeList v = c.getElementsByTagNameNS("*", "v");
        if ("s".equals(type) && v.getLength() > 0) return shared.get(Integer.parseInt(v.item(0).getTextContent().strip()));
        if ("inlineStr".equals(type)) {
            StringBuilder sb = new StringBuilder();
            NodeList t = c.getElementsByTagNameNS("*", "t");
            for (int i = 0; i < t.getLength(); i++) sb.append(t.item(i).getTextContent());
            return sb.toString();
        }
        return v.getLength() > 0 ? v.item(0).getTextContent() : "";
    }

    private static Document parse(byte[] xml) throws IOException {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            try (InputStream in = new java.io.ByteArrayInputStream(xml)) {
                return f.newDocumentBuilder().parse(in);
            }
        } catch (Exception e) {
            throw new IOException("XML no válido en el archivo", e);
        }
    }

    private static String sha256(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
