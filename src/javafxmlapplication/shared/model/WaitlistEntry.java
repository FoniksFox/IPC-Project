package javafxmlapplication.shared.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Solicitud de lista de espera: un cliente que quería reservar y no había mesa.
 * Se pasa de WAITING a OFFERED cuando se le ofrece una mesa libre; si acepta,
 * la solicitud se borra de la lista y se crea la reserva.
 */
public class WaitlistEntry {

    private String id;
    private String customerName;
    private String phone;
    private LocalDate date;
    /** Hora que quería el cliente. */
    private LocalTime desiredTime;
    /** Número de comensales. */
    private int partySize;
    /** Zona pedida, o null si le da igual. */
    private DiningZone zone;
    /** Momento en que se apuntó; ordena la lista (primero el que antes llegó). */
    private LocalDateTime signedUpAt;
    private WaitlistStatus status = WaitlistStatus.WAITING;
    /** Mesa ofrecida (por ejemplo "M5" o "M3+M4"); solo si el estado es OFFERED. */
    private String offeredTableId;
    /** Última mesa ofrecida (por ejemplo "M5" o "M3+M4"). Con estado WAITING es la que rechazó o dejó caducar. */
    private LocalDateTime offeredAt;

    public WaitlistEntry() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getDesiredTime() { return desiredTime; }
    public void setDesiredTime(LocalTime desiredTime) { this.desiredTime = desiredTime; }

    public int getPartySize() { return partySize; }
    public void setPartySize(int partySize) { this.partySize = partySize; }

    public DiningZone getZone() { return zone; }
    public void setZone(DiningZone zone) { this.zone = zone; }

    public LocalDateTime getSignedUpAt() { return signedUpAt; }
    public void setSignedUpAt(LocalDateTime signedUpAt) { this.signedUpAt = signedUpAt; }

    public WaitlistStatus getStatus() { return status; }
    public void setStatus(WaitlistStatus status) { this.status = status; }

    public String getOfferedTableId() { return offeredTableId; }
    public void setOfferedTableId(String offeredTableId) { this.offeredTableId = offeredTableId; }

    public LocalDateTime getOfferedAt() { return offeredAt; }
    public void setOfferedAt(LocalDateTime offeredAt) { this.offeredAt = offeredAt; }

    public boolean isOffered() {
        return status == WaitlistStatus.OFFERED;
    }

    @Override
    public String toString() {
        return id + " " + customerName + " " + date + " " + desiredTime + " (" + partySize + ")";
    }
}
