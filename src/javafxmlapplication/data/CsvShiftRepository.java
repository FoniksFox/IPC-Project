package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javafxmlapplication.shared.model.Shift;

/**
 * Turnos guardados en data/turnos.csv.
 * Formato: nombre;inicio;fin;dias;activo
 * Los días se escriben con la inicial (L M X J V S D) separados por '|', por ejemplo L|M|X|J|V.
 */
public class CsvShiftRepository implements DataRepository<Shift> {

    private static final String HEADER = "nombre;inicio;fin;dias;activo";
    /** Inicial de cada día, de lunes (posición 0) a domingo (posición 6). */
    private static final String DAY_LETTERS = "LMXJVSD";
    private final Path file;

    public CsvShiftRepository() {
        this(Path.of("data", "turnos.csv"));
    }

    public CsvShiftRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<Shift> loadAll() throws IOException {
        List<Shift> shifts = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            Shift s = new Shift(r[0], LocalTime.parse(r[1]), LocalTime.parse(r[2]));
            s.setDays(parseDays(r[3]));
            s.setActive(Boolean.parseBoolean(r[4]));
            shifts.add(s);
        }
        return shifts;
    }

    @Override
    public void saveAll(List<Shift> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Shift s : records) {
            rows.add(new String[]{
                s.getName(), s.getStart().toString(), s.getEnd().toString(),
                daysToText(s.getDays()), String.valueOf(s.isActive())
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }

    private static Set<DayOfWeek> parseDays(String text) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String token : text.split("\\|")) {
            if (token.isBlank()) {
                continue;
            }
            int i = DAY_LETTERS.indexOf(token.trim().toUpperCase());
            if (i < 0) {
                throw new IllegalArgumentException("Día no válido en turnos.csv: " + token);
            }
            days.add(DayOfWeek.of(i + 1));
        }
        return days;
    }

    private static String daysToText(Set<DayOfWeek> days) {
        List<String> letters = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            if (days.contains(d)) {
                letters.add(String.valueOf(DAY_LETTERS.charAt(d.getValue() - 1)));
            }
        }
        return String.join("|", letters);
    }
}