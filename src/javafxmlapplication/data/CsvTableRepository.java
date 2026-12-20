package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;

/**
 * Mesas guardadas en data/mesas.csv.
 * Formato: id;zona;capacidad;unibleCon;activa   (unibleCon separado por '|')
 */
public class CsvTableRepository implements DataRepository<DiningTable> {

    private static final String HEADER = "id;zona;capacidad;unibleCon;activa";
    private final Path file;

    public CsvTableRepository() {
        this(Path.of("data", "mesas.csv"));
    }

    public CsvTableRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<DiningTable> loadAll() throws IOException {
        List<DiningTable> tables = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            DiningTable t = new DiningTable(r[0], DiningZone.valueOf(r[1]), Integer.parseInt(r[2]));
            if (!r[3].isBlank()) {
                t.setJoinableWith(new ArrayList<>(Arrays.asList(r[3].split("\\|"))));
            }
            t.setActive(Boolean.parseBoolean(r[4]));
            tables.add(t);
        }
        return tables;
    }

    @Override
    public void saveAll(List<DiningTable> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (DiningTable t : records) {
            rows.add(new String[]{
                t.getId(), t.getZone().name(), String.valueOf(t.getCapacity()),
                String.join("|", t.getJoinableWith()), String.valueOf(t.isActive())
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }
}
