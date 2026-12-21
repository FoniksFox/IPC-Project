package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;

/**
 * Mesas guardadas en data/mesas.csv.
 * Formato: id;zona;capacidad;activa;componentes;descripcion;vigenteDesde;vigenteHasta.
 */
public class CsvTableRepository implements DataRepository<DiningTable> {

    private static final String HEADER = "id;zona;capacidad;activa;componentes;descripcion;vigenteDesde;vigenteHasta";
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
            t.setActive(Boolean.parseBoolean(r[3]));
            if (!r[4].isBlank()) {
                t.setComponentIds(new ArrayList<>(java.util.Arrays.asList(r[4].split("\\|"))));
            }
            t.setDescription(r[5]);
            t.setValidFrom(r[6].isBlank() ? null : LocalDate.parse(r[6]));
            t.setValidUntil(r[7].isBlank() ? null : LocalDate.parse(r[7]));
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
                String.valueOf(t.isActive()),
                String.join("|", t.getComponentIds()), t.getDescription(),
                t.getValidFrom() == null ? "" : t.getValidFrom().toString(),
                t.getValidUntil() == null ? "" : t.getValidUntil().toString()
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }
}
