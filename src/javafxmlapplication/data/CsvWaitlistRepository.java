package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.model.WaitlistStatus;

/**
 * Solicitudes de lista de espera guardadas en data/listaespera.csv.
 * Formato: id;nombre;telefono;fecha;horaDeseada;comensales;zona;apuntadoEn;estado;mesaOfrecida;ofrecidaEn
 * La zona, la mesa ofrecida y el momento de la oferta van vacíos si no aplican.
 */
public class CsvWaitlistRepository implements DataRepository<WaitlistEntry> {

    private static final String HEADER =
            "id;nombre;telefono;fecha;horaDeseada;comensales;zona;apuntadoEn;estado;mesaOfrecida;ofrecidaEn";
    private final Path file;

    public CsvWaitlistRepository() {
        this(Path.of("data", "listaespera.csv"));
    }

    public CsvWaitlistRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<WaitlistEntry> loadAll() throws IOException {
        List<WaitlistEntry> list = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            WaitlistEntry e = new WaitlistEntry();
            e.setId(r[0]);
            e.setCustomerName(r[1]);
            e.setPhone(r[2]);
            e.setDate(LocalDate.parse(r[3]));
            e.setDesiredTime(LocalTime.parse(r[4]));
            e.setPartySize(Integer.parseInt(r[5]));
            e.setZone(r[6].isBlank() ? null : DiningZone.valueOf(r[6]));
            e.setSignedUpAt(LocalDateTime.parse(r[7]));
            e.setStatus(WaitlistStatus.valueOf(r[8]));
            e.setOfferedTableId(r[9].isBlank() ? null : r[9]);
            e.setOfferedAt(r[10].isBlank() ? null : LocalDateTime.parse(r[10]));
            list.add(e);
        }
        return list;
    }

    @Override
    public void saveAll(List<WaitlistEntry> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (WaitlistEntry e : records) {
            rows.add(new String[]{
                e.getId(), e.getCustomerName(), e.getPhone(),
                e.getDate().toString(), e.getDesiredTime().toString(), String.valueOf(e.getPartySize()),
                e.getZone() == null ? "" : e.getZone().name(),
                e.getSignedUpAt().toString(), e.getStatus().name(),
                e.getOfferedTableId() == null ? "" : e.getOfferedTableId(),
                e.getOfferedAt() == null ? "" : e.getOfferedAt().toString()
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }
}