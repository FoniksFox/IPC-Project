package javafxmlapplication.shared.model;

import java.time.LocalDateTime;

/**
 * Política de señal (fianza) del restaurante: a partir de cuántos comensales se pide,
 * cuánto por persona y hasta cuándo se puede cancelar con devolución íntegra.
 */
public class DepositPolicy {

    private boolean active = true;
    /** Importe en euros por comensal. */
    private double amountPerPerson = 10;
    /** Número mínimo de comensales a partir del cual se pide señal. */
    private int minPartySize = 6;
    /** Horas de antelación mínimas para cancelar con devolución íntegra. */
    private int cancellationHours = 24;

    public DepositPolicy() {
    }

    public DepositPolicy(boolean active, double amountPerPerson, int minPartySize, int cancellationHours) {
        this.active = active;
        this.amountPerPerson = amountPerPerson;
        this.minPartySize = minPartySize;
        this.cancellationHours = cancellationHours;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public double getAmountPerPerson() { return amountPerPerson; }
    public void setAmountPerPerson(double amountPerPerson) { this.amountPerPerson = amountPerPerson; }

    public int getMinPartySize() { return minPartySize; }
    public void setMinPartySize(int minPartySize) { this.minPartySize = minPartySize; }

    public int getCancellationHours() { return cancellationHours; }
    public void setCancellationHours(int cancellationHours) { this.cancellationHours = cancellationHours; }

    /** Cierto si una reserva de ese tamaño tiene que pagar señal. */
    public boolean requiresDeposit(int partySize) {
        return active && partySize >= minPartySize;
    }

    /** Importe total de la señal (0 si no hace falta). */
    public double depositFor(int partySize) {
        return requiresDeposit(partySize) ? amountPerPerson * partySize : 0;
    }

    /** Cierto si, cancelando en el instante {@code now}, la señal se devuelve íntegra. */
    public boolean isRefundable(LocalDateTime reservationStart, LocalDateTime now) {
        return !now.isAfter(reservationStart.minusHours(cancellationHours));
    }
}
