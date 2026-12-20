package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;

/**
 * Reservas guardadas en data/reservas.csv.
 * Formato: codigo;nombre;telefono;fecha;hora;comensales;zona;canal;estado;mesa;observaciones
 */
public class CsvReservationRepository implements DataRepository<Reservation> {

    private static final String HEADER =
            "codigo;nombre;telefono;fecha;hora;comensales;zona;canal;estado;mesa;observaciones";
    private final Path file;

    public CsvReservationRepository() {
        this(Path.of("data", "reservas.csv"));
    }

    public CsvReservationRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<Reservation> loadAll() throws IOException {
        List<Reservation> list = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            Reservation res = new Reservation();
            res.setCode(r[0]);
            res.setCustomerName(r[1]);
            res.setPhone(r[2]);
            res.setDate(LocalDate.parse(r[3]));
            res.setTime(LocalTime.parse(r[4]));
            res.setPartySize(Integer.parseInt(r[5]));
            res.setPreferredZone(r[6].isBlank() ? null : DiningZone.valueOf(r[6]));
            res.setChannel(ReservationChannel.valueOf(r[7]));
            res.setStatus(ReservationStatus.valueOf(r[8]));
            res.setTableId(r[9].isBlank() ? null : r[9]);
            res.setNotes(r[10]);
            list.add(res);
        }
        return list;
    }

    @Override
    public void saveAll(List<Reservation> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Reservation r : records) {
            rows.add(new String[]{
                r.getCode(), r.getCustomerName(), r.getPhone(),
                r.getDate().toString(), r.getTime().toString(), String.valueOf(r.getPartySize()),
                r.getPreferredZone() == null ? "" : r.getPreferredZone().name(),
                r.getChannel().name(), r.getStatus().name(),
                r.getTableId() == null ? "" : r.getTableId(), r.getNotes()
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }
}
