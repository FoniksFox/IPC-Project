package javafxmlapplication.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lectura y escritura sencilla de ficheros CSV separados por ';'.
 * La primera línea es la cabecera. Los ';' dentro de un campo se cambian por ','.
 */
final class CsvSupport {

    static final String SEP = ";";

    private CsvSupport() {
    }

    static List<String[]> read(Path file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {          // se salta la cabecera
            String line = lines.get(i);
            if (!line.isBlank()) {
                rows.add(line.split(SEP, -1));
            }
        }
        return rows;
    }

    static void write(Path file, String header, List<String[]> rows) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        for (String[] row : rows) {
            String[] clean = new String[row.length];
            for (int i = 0; i < row.length; i++) {
                clean[i] = row[i] == null ? "" : row[i].replace(SEP, ",").replace("\n", " ");
            }
            lines.add(String.join(SEP, clean));
        }
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}
