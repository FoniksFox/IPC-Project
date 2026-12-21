package javafxmlapplication.shared.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafxmlapplication.data.CsvCustomerRepository;
import javafxmlapplication.data.CsvDepositPolicyRepository;
import javafxmlapplication.data.CsvReservationRepository;
import javafxmlapplication.data.CsvShiftRepository;
import javafxmlapplication.data.CsvTableRepository;
import javafxmlapplication.data.CsvWaitlistRepository;
import javafxmlapplication.data.DataRepository;
import javafxmlapplication.shared.model.Customer;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.model.WaitlistEntry;

/**
 * Acceso a todos los ficheros de datos del restaurante.
 * Cada servicio pide una {@link Snapshot} nueva antes de trabajar, así ve los cambios
 * que haya hecho el encargado desde la otra parte de la aplicación.
 */
public class RestaurantData {

    /** Foto de los datos en un momento dado. Las listas se pueden modificar y volver a guardar. */
    public static final class Snapshot {
        public final List<DiningTable> tables;
        public final List<Reservation> reservations;
        public final List<WaitlistEntry> waitlist;
        public final List<Shift> shifts;
        public final DepositPolicy policy;
        public final LocalDateTime now;

        Snapshot(List<DiningTable> tables, List<Reservation> reservations, List<WaitlistEntry> waitlist,
                 List<Shift> shifts, DepositPolicy policy, LocalDateTime now) {
            this.tables = tables;
            this.reservations = reservations;
            this.waitlist = waitlist;
            this.shifts = shifts;
            this.policy = policy;
            this.now = now;
        }
    }

    private final DataRepository<DiningTable> tableRepo;
    private final DataRepository<Reservation> reservationRepo;
    private final DataRepository<WaitlistEntry> waitlistRepo;
    private final DataRepository<Shift> shiftRepo;
    private final DataRepository<DepositPolicy> policyRepo;
    private final DataRepository<Customer> customerRepo;
    private final Clock clock;

    /** Usa la carpeta data/ del proyecto y el reloj del sistema. */
    public RestaurantData() {
        this(Path.of("data"), Clock.systemDefaultZone());
    }

    public RestaurantData(Path dir, Clock clock) {
        this.tableRepo = new CsvTableRepository(dir.resolve("mesas.csv"));
        this.reservationRepo = new CsvReservationRepository(dir.resolve("reservas.csv"));
        this.waitlistRepo = new CsvWaitlistRepository(dir.resolve("listaespera.csv"));
        this.shiftRepo = new CsvShiftRepository(dir.resolve("turnos.csv"));
        this.policyRepo = new CsvDepositPolicyRepository(dir.resolve("senal.csv"));
        this.customerRepo = new CsvCustomerRepository(dir.resolve("clientes.csv"));
        this.clock = clock;
    }

    /** Fecha y hora actuales, sin segundos fraccionados. */
    public LocalDateTime now() {
        return LocalDateTime.now(clock).withNano(0);
    }

    /**
     * Lee todos los ficheros. Si turnos.csv o senal.csv no existen o están vacíos,
     * usa los valores por defecto. Un dato mal escrito en un CSV se avisa como IOException.
     */
    public Snapshot snapshot() throws IOException {
        try {
            List<Shift> shifts = shiftRepo.loadAll();
            if (shifts.isEmpty()) {
                shifts = defaultShifts();
            }
            List<DepositPolicy> policies = policyRepo.loadAll();
            DepositPolicy policy = policies.isEmpty() ? new DepositPolicy() : policies.get(0);
            return new Snapshot(tableRepo.loadAll(), reservationRepo.loadAll(), waitlistRepo.loadAll(),
                    shifts, policy, now());
        } catch (RuntimeException e) {
            throw new IOException("Hay un dato mal escrito en los ficheros de la carpeta data: " + e.getMessage(), e);
        }
    }

    public void saveReservations(List<Reservation> reservations) throws IOException {
        reservationRepo.saveAll(reservations);
    }

    public void saveTables(List<DiningTable> tables) throws IOException {
        tableRepo.saveAll(tables);
    }

    public void saveShifts(List<Shift> shifts) throws IOException {
        shiftRepo.saveAll(shifts);
    }

    public void saveDepositPolicy(DepositPolicy policy) throws IOException {
        policyRepo.saveAll(Arrays.asList(policy));
    }

    public void saveWaitlist(List<WaitlistEntry> waitlist) throws IOException {
        waitlistRepo.saveAll(waitlist);
    }

    /** Guarda o actualiza el nombre y el correo del cliente con ese teléfono. */
    public void rememberCustomer(String name, String phone, String email) throws IOException {
        List<Customer> customers = loadCustomers();
        Customer found = null;
        for (Customer c : customers) {
            if (c.getPhone().equals(phone)) {
                found = c;
            }
        }
        if (found == null) {
            customers.add(new Customer(name, phone, email));
        } else {
            found.setName(name);
            if (email != null && !email.isBlank()) {
                found.setEmail(email);
            }
        }
        customerRepo.saveAll(customers);
    }

    public List<Customer> loadCustomers() throws IOException {
        try {
            return new ArrayList<>(customerRepo.loadAll());
        } catch (RuntimeException e) {
            throw new IOException("Hay un dato mal escrito en data/clientes.csv: " + e.getMessage(), e);
        }
    }

    static List<Shift> defaultShifts() {
        return new ArrayList<>(Arrays.asList(
                new Shift("Comida", LocalTime.of(13, 0), LocalTime.of(16, 30)),
                new Shift("Cena", LocalTime.of(20, 0), LocalTime.of(23, 30))));
    }
}
