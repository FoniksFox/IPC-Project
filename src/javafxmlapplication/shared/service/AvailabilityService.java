package javafxmlapplication.shared.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;

/**
 * Calcula qué horas se pueden reservar y qué mesas hay libres.
 * Igual que en el plano de sala, una mesa solo puede tener una reserva por turno
 * (comida si empieza antes de las 17:00, cena si empieza después). Las mesas que están
 * ofrecidas a alguien de la lista de espera tampoco se pueden dar a otra reserva.
 */
public class AvailabilityService {

    /** Cada cuántos minutos se puede elegir la hora dentro de un turno. */
    public static final int STEP_MINUTES = 15;
    /** Hora a partir de la cual una reserva cuenta como cena (la misma que usa el plano de sala). */
    public static final LocalTime DINNER_START = LocalTime.of(17, 0);

    /** Un turno con mesas libres para un grupo: en qué zonas y a qué horas se puede reservar. */
    public static final class FreeSlot {
        public final Shift shift;
        public final Set<DiningZone> zones;
        public final List<LocalTime> times;

        FreeSlot(Shift shift, Set<DiningZone> zones, List<LocalTime> times) {
            this.shift = shift;
            this.zones = zones;
            this.times = times;
        }
    }

    /** "COMIDA" o "CENA": reservas con la misma clave el mismo día se disputan las mesas. */
    public static String shiftKey(LocalTime time) {
        return time.isBefore(DINNER_START) ? "COMIDA" : "CENA";
    }

    /** Separa "M3+M4" en ["M3", "M4"]; devuelve una lista vacía si no hay mesa. */
    public static List<String> tableIdsOf(String tableId) {
        if (tableId == null || tableId.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(tableId.trim().split("\\+")));
    }

    /** Horas que se pueden elegir ese día: las de los turnos activos, de 15 en 15 minutos, y futuras si es hoy. */
    public List<LocalTime> bookableTimes(Snapshot s, LocalDate date) {
        Set<LocalTime> times = new TreeSet<>();
        if (date.isBefore(s.now.toLocalDate())) {
            return new ArrayList<>(times);
        }
        for (Shift shift : s.shifts) {
            if (!shift.appliesTo(date)) {
                continue;
            }
            for (LocalTime t = shift.getStart(); t.isBefore(shift.getEnd()); t = t.plusMinutes(STEP_MINUTES)) {
                if (date.isAfter(s.now.toLocalDate()) || t.isAfter(s.now.toLocalTime())) {
                    times.add(t);
                }
                if (t.plusMinutes(STEP_MINUTES).isBefore(t)) {
                    break; // dio la vuelta a medianoche
                }
            }
        }
        return new ArrayList<>(times);
    }

    public boolean isBookable(Snapshot s, LocalDate date, LocalTime time) {
        return bookableTimes(s, date).contains(time);
    }

    /** Ids de las mesas que ya no están libres para ese día y turno. */
    public Set<String> busyTableIds(Snapshot s, LocalDate date, LocalTime time,
                                    String ignoreReservation, String ignoreEntry) {
        String key = shiftKey(time);
        Set<String> busy = new HashSet<>();
        for (Reservation r : s.reservations) {
            boolean active = r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.ARRIVED;
            if (!active || !r.getDate().equals(date) || !shiftKey(r.getTime()).equals(key)) {
                continue;
            }
            if (r.getCode().equals(ignoreReservation)) {
                continue;
            }
            busy.addAll(tableIdsOf(r.getTableId()));
        }
        for (WaitlistEntry e : s.waitlist) {
            if (!e.isOffered() || e.getId().equals(ignoreEntry) || WaitlistService.isExpired(e, s.now)) {
                continue;
            }
            if (e.getDate().equals(date) && shiftKey(e.getDesiredTime()).equals(key)) {
                busy.addAll(tableIdsOf(e.getOfferedTableId()));
            }
        }
        return busy;
    }

    /**
     * Mesas (o parejas de mesas unidas) libres para ese grupo, de mejor a peor:
     * primero las de menor aforo y, a igualdad, las de interior.
     * Solo se unen dos mesas si ninguna mesa sola tiene aforo suficiente.
     *
     * @param zone zona pedida; null si le da igual
     * @param ignoreReservation reserva que no cuenta como ocupada (al modificarla)
     * @param ignoreEntry solicitud de lista de espera cuya oferta no cuenta como ocupada
     */
    public List<TableAssignment> options(Snapshot s, LocalDate date, LocalTime time, int partySize,
                                         DiningZone zone, String ignoreReservation, String ignoreEntry) {
        Set<String> busy = busyTableIds(s, date, time, ignoreReservation, ignoreEntry);
        List<DiningTable> free = new ArrayList<>();
        for (DiningTable t : s.tables) {
            if (t.isActive() && !busy.contains(t.getId()) && (zone == null || t.getZone() == zone)) {
                free.add(t);
            }
        }
        List<TableAssignment> result = new ArrayList<>();
        for (DiningTable t : free) {
            if (t.getCapacity() >= partySize) {
                result.add(new TableAssignment(t));
            }
        }
        if (result.isEmpty()) {
            for (DiningTable t : free) {
                for (String otherId : t.getJoinableWith()) {
                    DiningTable o = find(free, otherId);
                    if (o != null && t.getId().compareTo(o.getId()) < 0 && o.getZone() == t.getZone()
                            && t.getCapacity() + o.getCapacity() >= partySize) {
                        result.add(new TableAssignment(t, o));
                    }
                }
            }
        }
        result.sort(Comparator.comparingInt(TableAssignment::capacity)
                .thenComparingInt(a -> a.zone() == DiningZone.INTERIOR ? 0 : 1)
                .thenComparing(TableAssignment::id));
        return result;
    }

    /** La mejor mesa libre, o null si no hay ninguna. */
    public TableAssignment best(Snapshot s, LocalDate date, LocalTime time, int partySize,
                                DiningZone zone, String ignoreReservation, String ignoreEntry) {
        List<TableAssignment> options = options(s, date, time, partySize, zone, ignoreReservation, ignoreEntry);
        return options.isEmpty() ? null : options.get(0);
    }

    /**
     * Turnos de ese día que todavía tienen mesa para el grupo, con las zonas y horas posibles.
     * Se usa en el aviso «Sin espacio libre» para ofrecer alternativas.
     */
    public List<FreeSlot> freeSlots(Snapshot s, LocalDate date, int partySize) {
        List<LocalTime> times = bookableTimes(s, date);
        List<FreeSlot> slots = new ArrayList<>();
        for (Shift shift : s.shifts) {
            List<LocalTime> inShift = new ArrayList<>();
            for (LocalTime t : times) {
                if (shift.contains(t)) {
                    inShift.add(t);
                }
            }
            if (inShift.isEmpty()) {
                continue;
            }
            Set<DiningZone> zones = EnumSet.noneOf(DiningZone.class);
            for (DiningZone z : DiningZone.values()) {
                if (best(s, date, inShift.get(0), partySize, z, null, null) != null) {
                    zones.add(z);
                }
            }
            if (!zones.isEmpty()) {
                slots.add(new FreeSlot(shift, zones, inShift));
            }
        }
        return slots;
    }

    private static DiningTable find(List<DiningTable> tables, String id) {
        for (DiningTable t : tables) {
            if (t.getId().equals(id)) {
                return t;
            }
        }
        return null;
    }
}