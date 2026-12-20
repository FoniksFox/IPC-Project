package javafxmlapplication.shared.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;

/**
 * Crear, modificar, cancelar y consultar las reservas del cliente.
 * Cada operación lee los datos de nuevo y guarda el resultado en los ficheros.
 */
public class ReservationService {

    /** Resultado de cancelar: si había señal pagada y si se devuelve. */
    public static final class CancellationResult {
        public final Reservation reservation;
        public final boolean depositPaid;
        /** Importe de la señal pagada (0 si no había). */
        public final double amount;
        /** Cierto si se cancela dentro del plazo de la política de señal y corresponde devolverla. */
        public final boolean refundable;

        CancellationResult(Reservation reservation, boolean depositPaid, double amount, boolean refundable) {
            this.reservation = reservation;
            this.depositPaid = depositPaid;
            this.amount = amount;
            this.refundable = refundable;
        }
    }

    private final RestaurantData data;
    private final AvailabilityService availability = new AvailabilityService();

    public ReservationService(RestaurantData data) {
        this.data = data;
    }

    /** Código que tendrá la próxima reserva: R-1051 si la última es R-1050. */
    public String nextCode() throws IOException {
        return nextCode(data.snapshot().reservations);
    }

    /**
     * Comprueba que la fecha y la hora se pueden reservar.
     *
     * @return el error escrito para el cliente, o null si se puede
     */
    public String slotError(LocalDate date, LocalTime time) throws IOException {
        if (date == null) {
            return "Elige la fecha de la reserva.";
        }
        if (time == null) {
            return "Elige la hora y los minutos de la reserva.";
        }
        Snapshot s = data.snapshot();
        if (date.isBefore(s.now.toLocalDate())) {
            return "Esa fecha ya ha pasado. Elige hoy o un día posterior.";
        }
        if (!availability.isBookable(s, date, time)) {
            return "A esa hora no hay servicio. Elige una hora dentro de los turnos del restaurante.";
        }
        return null;
    }

    /** La mejor mesa libre para esa reserva, o null si no hay ninguna. */
    public TableAssignment findTable(BookingRequest req) throws IOException {
        return availability.best(data.snapshot(), req.getDate(), req.getTime(), req.getPartySize(),
                req.getZone(), null, null);
    }

    /** Turnos con mesa libre ese día para el grupo, para ofrecer alternativas. */
    public List<AvailabilityService.FreeSlot> freeSlots(LocalDate date, int partySize) throws IOException {
        return availability.freeSlots(data.snapshot(), date, partySize);
    }

    /**
     * Guarda la reserva como confirmada y le asigna mesa automáticamente.
     *
     * @param code código que se le enseñó al cliente en el resumen; si ya lo ha cogido otra reserva se genera otro
     * @param depositPaid si el cliente ha pagado la señal
     * @throws NoTableAvailableException si entretanto se ha ocupado la última mesa
     */
    public Reservation confirm(BookingRequest req, String code, boolean depositPaid)
            throws IOException, NoTableAvailableException {
        Snapshot s = data.snapshot();
        TableAssignment table = availability.best(s, req.getDate(), req.getTime(), req.getPartySize(),
                req.getZone(), null, null);
        if (table == null) {
            throw new NoTableAvailableException();
        }
        Reservation r = new Reservation();
        r.setCode(isCodeTaken(s.reservations, code) ? nextCode(s.reservations) : code);
        r.setCustomerName(req.getName());
        r.setPhone(ClientValidation.normalizePhone(req.getPhone()));
        r.setDate(req.getDate());
        r.setTime(req.getTime());
        r.setPartySize(req.getPartySize());
        r.setPreferredZone(req.getZone());
        r.setChannel(ReservationChannel.APP);
        r.setStatus(ReservationStatus.CONFIRMED);
        r.setTableId(table.id());
        r.setNotes("");
        if (depositPaid) {
            DepositService.markPaid(r);
        }
        s.reservations.add(r);
        data.saveReservations(s.reservations);
        data.rememberCustomer(r.getCustomerName(), r.getPhone(), req.getEmail());
        return r;
    }

    /**
     * Convierte en reserva una solicitud de la lista de espera a la que se le ha ofrecido mesa.
     * La mesa es la que se ofreció, y la solicitud sale de la lista.
     *
     * @throws NoTableAvailableException si la oferta ya ha caducado o la mesa ya no está libre
     */
    public Reservation confirmFromWaitlist(String entryId, String code, boolean depositPaid)
            throws IOException, NoTableAvailableException {
        Snapshot s = data.snapshot();
        WaitlistEntry entry = null;
        for (WaitlistEntry e : s.waitlist) {
            if (e.getId().equals(entryId)) {
                entry = e;
            }
        }
        if (entry == null || !entry.isOffered() || WaitlistService.isExpired(entry, s.now)) {
            throw new NoTableAvailableException("La oferta de mesa ha caducado. Sigues en la lista de espera "
                    + "y te avisaremos si se libera otra mesa.");
        }
        java.util.Set<String> busy = availability.busyTableIds(s, entry.getDate(), entry.getDesiredTime(),
                null, entry.getId());
        for (String id : AvailabilityService.tableIdsOf(entry.getOfferedTableId())) {
            if (busy.contains(id)) {
                throw new NoTableAvailableException("La mesa ofrecida ya no está libre.");
            }
        }
        Reservation r = new Reservation();
        r.setCode(isCodeTaken(s.reservations, code) ? nextCode(s.reservations) : code);
        r.setCustomerName(entry.getCustomerName());
        r.setPhone(entry.getPhone());
        r.setDate(entry.getDate());
        r.setTime(entry.getDesiredTime());
        r.setPartySize(entry.getPartySize());
        r.setPreferredZone(entry.getZone());
        r.setChannel(ReservationChannel.APP);
        r.setStatus(ReservationStatus.CONFIRMED);
        r.setTableId(entry.getOfferedTableId());
        r.setNotes("");
        if (depositPaid) {
            DepositService.markPaid(r);
        }
        s.reservations.add(r);
        s.waitlist.remove(entry);
        data.saveReservations(s.reservations);
        data.saveWaitlist(s.waitlist);
        return r;
    }

    /**
     * Cambia la fecha, la hora o el número de personas de una reserva confirmada.
     * Mantiene su mesa si sigue libre y cabe el grupo; si no, busca otra de la misma zona.
     *
     * @throws NoTableAvailableException si no hay mesa para los nuevos datos (la reserva no cambia)
     */
    public Reservation modify(String code, LocalDate date, LocalTime time, int partySize)
            throws IOException, NoTableAvailableException {
        Snapshot s = data.snapshot();
        Reservation r = findIn(s.reservations, code);
        if (r == null || r.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException("Solo se pueden modificar reservas confirmadas.");
        }
        java.util.Set<String> busy = availability.busyTableIds(s, date, time, code, null);
        List<String> current = AvailabilityService.tableIdsOf(r.getTableId());
        boolean keep = !current.isEmpty();
        int capacity = 0;
        for (String id : current) {
            DiningTable t = findTable(s.tables, id);
            if (t == null || !t.isActive() || busy.contains(id)) {
                keep = false;
            } else {
                capacity += t.getCapacity();
            }
        }
        String newTable;
        if (keep && capacity >= partySize) {
            newTable = r.getTableId();
        } else {
            TableAssignment best = availability.best(s, date, time, partySize, r.getPreferredZone(), code, null);
            if (best == null) {
                throw new NoTableAvailableException();
            }
            newTable = best.id();
        }
        r.setDate(date);
        r.setTime(time);
        r.setPartySize(partySize);
        r.setTableId(newTable);
        data.saveReservations(s.reservations);
        return r;
    }

    /**
     * Cancela una reserva confirmada y libera su mesa.
     * El resultado dice si había señal pagada y si, por el plazo de la política, se devuelve.
     */
    public CancellationResult cancel(String code) throws IOException {
        Snapshot s = data.snapshot();
        Reservation r = findIn(s.reservations, code);
        if (r == null || r.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException("Solo se pueden cancelar reservas confirmadas.");
        }
        boolean paid = DepositService.isPaid(r);
        double amount = paid ? s.policy.getAmountPerPerson() * r.getPartySize() : 0;
        boolean refundable = paid && s.policy.isRefundable(LocalDateTime.of(r.getDate(), r.getTime()), s.now);
        r.setStatus(ReservationStatus.CANCELLED);
        r.setTableId("");
        data.saveReservations(s.reservations);
        return new CancellationResult(r, paid, amount, refundable);
    }

    /** Reserva con ese código, o null. */
    public Reservation find(String code) throws IOException {
        return findIn(data.snapshot().reservations, code);
    }

    /** Reservas confirmadas o con los clientes ya llegados desde hoy en adelante, por fecha y hora. */
    public List<Reservation> current(String phone) throws IOException {
        Snapshot s = data.snapshot();
        List<Reservation> list = new ArrayList<>();
        for (Reservation r : ofPhone(s, phone)) {
            boolean active = r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.ARRIVED;
            if (active && !r.getDate().isBefore(s.now.toLocalDate())) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getTime));
        return list;
    }

    /** Reservas pasadas, canceladas o con «no presentado», las más recientes primero. */
    public List<Reservation> history(String phone) throws IOException {
        Snapshot s = data.snapshot();
        List<Reservation> list = new ArrayList<>();
        for (Reservation r : ofPhone(s, phone)) {
            boolean active = r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.ARRIVED;
            if (!active || r.getDate().isBefore(s.now.toLocalDate())) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getTime).reversed());
        return list;
    }

    private List<Reservation> ofPhone(Snapshot s, String phone) {
        String wanted = ClientValidation.normalizePhone(phone);
        List<Reservation> list = new ArrayList<>();
        for (Reservation r : s.reservations) {
            if (ClientValidation.normalizePhone(r.getPhone()).equals(wanted)) {
                list.add(r);
            }
        }
        return list;
    }

    private static Reservation findIn(List<Reservation> reservations, String code) {
        for (Reservation r : reservations) {
            if (r.getCode().equals(code)) {
                return r;
            }
        }
        return null;
    }

    private static DiningTable findTable(List<DiningTable> tables, String id) {
        for (DiningTable t : tables) {
            if (t.getId().equals(id)) {
                return t;
            }
        }
        return null;
    }

    private static boolean isCodeTaken(List<Reservation> reservations, String code) {
        return code == null || findIn(reservations, code) != null;
    }

    private static String nextCode(List<Reservation> reservations) {
        int max = 1000;
        for (Reservation r : reservations) {
            if (r.getCode().startsWith("R-")) {
                try {
                    max = Math.max(max, Integer.parseInt(r.getCode().substring(2)));
                } catch (NumberFormatException e) {
                    // código con otro formato: no cuenta
                }
            }
        }
        return "R-" + (max + 1);
    }
}