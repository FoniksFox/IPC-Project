package javafxmlapplication.shared.service;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.model.WaitlistStatus;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;

/**
 * Lista de espera del restaurante vista desde el cliente: apuntarse, ver la posición,
 * quitarse y recibir una oferta cuando se libera una mesa compatible.
 *
 * Una solicitud con estado OFFERED tiene una mesa ofrecida durante {@link #OFFER_MINUTES} minutos.
 * Si el cliente dice que no o la oferta caduca, la solicitud vuelve a WAITING y guarda en
 * offeredTableId la mesa rechazada para no ofrecérsela otra vez.
 */
public class WaitlistService {

    /** Minutos que tiene el cliente para aceptar la mesa ofrecida. */
    public static final int OFFER_MINUTES = 10;

    private final RestaurantData data;
    private final AvailabilityService availability = new AvailabilityService();

    public WaitlistService(RestaurantData data) {
        this.data = data;
    }

    /** Cierto si la solicitud tiene una oferta que ya ha pasado de plazo. */
    public static boolean isExpired(WaitlistEntry e, LocalDateTime now) {
        return e.isOffered() && e.getOfferedAt() != null
                && now.isAfter(e.getOfferedAt().plusMinutes(OFFER_MINUTES));
    }

    /** Minutos que le quedan para aceptar la oferta (redondeado hacia arriba; 0 si no hay oferta). */
    public static int minutesLeft(WaitlistEntry e, LocalDateTime now) {
        if (!e.isOffered() || e.getOfferedAt() == null) {
            return 0;
        }
        long seconds = Duration.between(now, e.getOfferedAt().plusMinutes(OFFER_MINUTES)).getSeconds();
        return (int) Math.max(0, (seconds + 59) / 60);
    }

    /** Hora actual según el reloj del restaurante (para calcular los minutos que quedan). */
    public LocalDateTime now() {
        return data.now();
    }

    /**
     * Apunta al cliente a la lista de espera. Si ya tenía una solicitud igual (mismo teléfono, fecha y hora),
     * devuelve esa en lugar de crear otra.
     */
    public WaitlistEntry join(BookingRequest req) throws IOException {
        Snapshot s = data.snapshot();
        String phone = ClientValidation.normalizePhone(req.getPhone());
        for (WaitlistEntry e : s.waitlist) {
            if (e.getPhone().equals(phone) && e.getDate().equals(req.getDate())
                    && e.getDesiredTime().equals(req.getTime())) {
                return e;
            }
        }
        WaitlistEntry e = new WaitlistEntry();
        e.setId(nextId(s.waitlist));
        e.setCustomerName(req.getName());
        e.setPhone(phone);
        e.setDate(req.getDate());
        e.setDesiredTime(req.getTime());
        e.setPartySize(req.getPartySize());
        e.setZone(req.getZone());
        e.setSignedUpAt(s.now);
        e.setStatus(WaitlistStatus.WAITING);
        s.waitlist.add(e);
        data.saveWaitlist(s.waitlist);
        data.rememberCustomer(req.getName(), phone, req.getEmail());
        return e;
    }

    /** Solicitudes de ese teléfono, por fecha y hora. */
    public List<WaitlistEntry> findByPhone(String phone) throws IOException {
        String wanted = ClientValidation.normalizePhone(phone);
        List<WaitlistEntry> list = new ArrayList<>();
        for (WaitlistEntry e : data.snapshot().waitlist) {
            if (e.getPhone().equals(wanted)) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(WaitlistEntry::getDate).thenComparing(WaitlistEntry::getDesiredTime));
        return list;
    }

    /** Solicitud con ese id, o null. */
    public WaitlistEntry find(String id) throws IOException {
        for (WaitlistEntry e : data.snapshot().waitlist) {
            if (e.getId().equals(id)) {
                return e;
            }
        }
        return null;
    }

    /** Solicitudes de ese teléfono con una mesa ofrecida que todavía no ha caducado. */
    public List<WaitlistEntry> offersFor(String phone) throws IOException {
        Snapshot s = data.snapshot();
        String wanted = ClientValidation.normalizePhone(phone);
        List<WaitlistEntry> list = new ArrayList<>();
        for (WaitlistEntry e : s.waitlist) {
            if (e.getPhone().equals(wanted) && e.isOffered() && !isExpired(e, s.now)) {
                list.add(e);
            }
        }
        return list;
    }

    /** Posición (1, 2, 3...) de la solicitud entre las del mismo día y turno, por orden de llegada. */
    public int position(String entryId) throws IOException {
        Snapshot s = data.snapshot();
        WaitlistEntry target = null;
        for (WaitlistEntry e : s.waitlist) {
            if (e.getId().equals(entryId)) {
                target = e;
            }
        }
        if (target == null) {
            return 0;
        }
        String key = AvailabilityService.shiftKey(target.getDesiredTime());
        int position = 1;
        for (WaitlistEntry e : s.waitlist) {
            boolean sameList = e.getDate().equals(target.getDate())
                    && AvailabilityService.shiftKey(e.getDesiredTime()).equals(key);
            boolean before = e.getSignedUpAt().isBefore(target.getSignedUpAt())
                    || (e.getSignedUpAt().equals(target.getSignedUpAt()) && e.getId().compareTo(target.getId()) < 0);
            if (sameList && before) {
                position++;
            }
        }
        return position;
    }

    /** El cliente se quita de la lista de espera. */
    public void leave(String entryId) throws IOException {
        Snapshot s = data.snapshot();
        s.waitlist.removeIf(e -> e.getId().equals(entryId));
        data.saveWaitlist(s.waitlist);
    }

    /** El cliente rechaza la mesa ofrecida: sigue en la lista, pero no se le vuelve a ofrecer esa mesa. */
    public void decline(String entryId) throws IOException {
        Snapshot s = data.snapshot();
        for (WaitlistEntry e : s.waitlist) {
            if (e.getId().equals(entryId) && e.isOffered()) {
                e.setStatus(WaitlistStatus.WAITING);
                e.setOfferedAt(null);
            }
        }
        data.saveWaitlist(s.waitlist);
    }

    /**
     * Pone al día la lista de espera: borra las solicitudes cuya fecha ya ha pasado, devuelve a «esperando»
     * las ofertas caducadas y ofrece las mesas libres a las solicitudes compatibles, por orden de llegada.
     * La parte cliente la llama cada pocos segundos para simular que el sistema avisa solo.
     *
     * @return cuántas ofertas nuevas se han hecho
     */
    public int refreshOffers() throws IOException {
        Snapshot s = data.snapshot();
        boolean changed = false;
        int created = 0;
        for (int i = s.waitlist.size() - 1; i >= 0; i--) {
            WaitlistEntry e = s.waitlist.get(i);
            LocalDateTime wanted = LocalDateTime.of(e.getDate(), e.getDesiredTime());
            if (!wanted.isAfter(s.now)) {
                s.waitlist.remove(i);
                changed = true;
            } else if (isExpired(e, s.now)) {
                e.setStatus(WaitlistStatus.WAITING);
                e.setOfferedAt(null);
                changed = true;
            }
        }
        List<WaitlistEntry> waiting = new ArrayList<>();
        for (WaitlistEntry e : s.waitlist) {
            if (e.getStatus() == WaitlistStatus.WAITING) {
                waiting.add(e);
            }
        }
        waiting.sort(Comparator.comparing(WaitlistEntry::getSignedUpAt).thenComparing(WaitlistEntry::getId));
        for (WaitlistEntry e : waiting) {
            TableAssignment chosen = null;
            for (TableAssignment a : availability.options(s, e.getDate(), e.getDesiredTime(), e.getPartySize(),
                    e.getZone(), null, e.getId())) {
                if (!a.id().equals(e.getOfferedTableId())) {
                    chosen = a;
                    break;
                }
            }
            if (chosen != null) {
                e.setStatus(WaitlistStatus.OFFERED);
                e.setOfferedTableId(chosen.id());
                e.setOfferedAt(s.now);
                changed = true;
                created++;
            }
        }
        if (changed) {
            data.saveWaitlist(s.waitlist);
        }
        return created;
    }

    private static String nextId(List<WaitlistEntry> list) {
        int max = 1000;
        for (WaitlistEntry e : list) {
            if (e.getId().startsWith("W-")) {
                try {
                    max = Math.max(max, Integer.parseInt(e.getId().substring(2)));
                } catch (NumberFormatException ex) {
                    // id con otro formato: no cuenta
                }
            }
        }
        return "W-" + (max + 1);
    }
}