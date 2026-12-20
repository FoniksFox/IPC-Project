package javafxmlapplication.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafxmlapplication.shared.model.Customer;

/**
 * Clientes guardados en data/clientes.csv.
 * Formato: telefono;nombre;correo
 * Sirve para recordar el correo de cada cliente, que no está en el fichero de reservas.
 */
public class CsvCustomerRepository implements DataRepository<Customer> {

    private static final String HEADER = "telefono;nombre;correo";
    private final Path file;

    public CsvCustomerRepository() {
        this(Path.of("data", "clientes.csv"));
    }

    public CsvCustomerRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<Customer> loadAll() throws IOException {
        List<Customer> list = new ArrayList<>();
        for (String[] r : CsvSupport.read(file)) {
            list.add(new Customer(r[1], r[0], r[2]));
        }
        return list;
    }

    @Override
    public void saveAll(List<Customer> records) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Customer c : records) {
            rows.add(new String[]{c.getPhone(), c.getName(), c.getEmail()});
        }
        CsvSupport.write(file, HEADER, rows);
    }
}