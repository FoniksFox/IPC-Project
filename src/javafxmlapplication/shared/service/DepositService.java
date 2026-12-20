package javafxmlapplication.shared.service;

import java.io.IOException;
import java.util.Locale;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.model.Reservation;

/**
 * Señal (fianza) de las reservas. Una reserva con la señal pagada lleva la anotación
 * «Señal pagada» en sus observaciones, como en la reserva R-1050 del fichero de ejemplo.
 */
public class DepositService {

    public static final String PAID_NOTE = "Señal pagada";
    private final RestaurantData data;

    public DepositService(RestaurantData data) {
        this.data = data;
    }

    public DepositPolicy policy() throws IOException {
        return data.snapshot().policy;
    }

    public boolean requiresDeposit(int partySize) throws IOException {
        return policy().requiresDeposit(partySize);
    }

    public double amountFor(int partySize) throws IOException {
        return policy().depositFor(partySize);
    }

    public static boolean isPaid(Reservation r) {
        return r.getNotes().toLowerCase(Locale.ROOT).contains(PAID_NOTE.toLowerCase(Locale.ROOT));
    }

    /** Añade «Señal pagada» a las observaciones si todavía no está. */
    public static void markPaid(Reservation r) {
        if (isPaid(r)) {
            return;
        }
        r.setNotes(r.getNotes().isBlank() ? PAID_NOTE : r.getNotes() + ". " + PAID_NOTE);
    }
}