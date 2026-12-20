package javafxmlapplication.shared.service;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;

/**
 * Identificación del cliente en «Mis reservas» con un código temporal que se envía por SMS.
 * El envío es simulado: {@link #requestCode} devuelve el código para que la pantalla lo enseñe.
 */
public class IdentificationService {

    /** Minutos que dura un código. */
    public static final int CODE_MINUTES = 5;
    /** Intentos permitidos antes de que haya que pedir otro código. */
    public static final int MAX_ATTEMPTS = 3;

    private static final class Pending {
        final String code;
        final LocalDateTime expiresAt;
        int attempts;

        Pending(String code, LocalDateTime expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }
    }

    /** Códigos pendientes por teléfono; se comparten entre pantallas porque viven mientras la app está abierta. */
    private static final Map<String, Pending> PENDING = new HashMap<>();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RestaurantData data;

    public IdentificationService(RestaurantData data) {
        this.data = data;
    }

    /**
     * Genera un código de 6 cifras para ese teléfono.
     *
     * @return el código, o vacío si el teléfono no tiene ninguna reserva ni solicitud de lista de espera
     */
    public Optional<String> requestCode(String phone) throws IOException {
        String normalized = ClientValidation.normalizePhone(phone);
        if (!isKnown(normalized)) {
            return Optional.empty();
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        synchronized (PENDING) {
            PENDING.put(normalized, new Pending(code, data.now().plusMinutes(CODE_MINUTES)));
        }
        return Optional.of(code);
    }

    /** Comprueba el código escrito. Un código correcto solo vale una vez. */
    public boolean verify(String phone, String code) {
        String normalized = ClientValidation.normalizePhone(phone);
        synchronized (PENDING) {
            Pending p = PENDING.get(normalized);
            if (p == null) {
                return false;
            }
            if (data.now().isAfter(p.expiresAt)) {
                PENDING.remove(normalized);
                return false;
            }
            if (code != null && p.code.equals(code.trim())) {
                PENDING.remove(normalized);
                return true;
            }
            p.attempts++;
            if (p.attempts >= MAX_ATTEMPTS) {
                PENDING.remove(normalized);
            }
            return false;
        }
    }

    private boolean isKnown(String normalizedPhone) throws IOException {
        Snapshot s = data.snapshot();
        for (Reservation r : s.reservations) {
            if (ClientValidation.normalizePhone(r.getPhone()).equals(normalizedPhone)) {
                return true;
            }
        }
        for (WaitlistEntry e : s.waitlist) {
            if (e.getPhone().equals(normalizedPhone)) {
                return true;
            }
        }
        return false;
    }
}