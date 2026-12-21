package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafxmlapplication.shared.model.DepositPolicy;

/**
 * Política de señal guardada en data/senal.csv (una sola fila de datos).
 * Formato: activa;importePorPersona;minimoComensales;plazoCancelacionHoras
 * Si el fichero no existe, {@link #loadAll()} devuelve una lista vacía.
 */
public class CsvDepositPolicyRepository implements DataRepository<DepositPolicy> {

    private static final String HEADER = "activa;importePorPersona;minimoComensales;plazoCancelacionHoras";
    private final Path file;

    public CsvDepositPolicyRepository() {
        this(Path.of("data", "senal.csv"));
    }

    public CsvDepositPolicyRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<DepositPolicy> loadAll() throws IOException {
        List<DepositPolicy> list = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            list.add(new DepositPolicy(
                    Boolean.parseBoolean(r[0]),
                    Double.parseDouble(r[1]),
                    Integer.parseInt(r[2]),
                    Integer.parseInt(r[3])));
        }
        return list;
    }

    @Override
    public void saveAll(List<DepositPolicy> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (DepositPolicy p : records) {
            rows.add(new String[]{
                String.valueOf(p.isActive()), String.format(Locale.ROOT, "%.2f", p.getAmountPerPerson()),
                String.valueOf(p.getMinPartySize()), String.valueOf(p.getCancellationHours())
            });
        }
        CsvSupport.write(file, HEADER, rows);
    }
}
