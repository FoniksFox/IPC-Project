package javafxmlapplication.shared.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reserva de un cliente. La mesa puede estar sin asignar (tableId == null).
 */
public class Reservation {

    private String code;
    private String customerName;
    private String phone;
    private LocalDate date;
    private LocalTime time;
    /** Número de comensales. */
    private int partySize;
    private DiningZone preferredZone;
    private ReservationChannel channel;
    private ReservationStatus status = ReservationStatus.CONFIRMED;
    /** Código de la mesa asignada, o null si aún no tiene mesa. */
    private String tableId;
    private String notes = "";

    public Reservation() {
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }

    public int getPartySize() { return partySize; }
    public void setPartySize(int partySize) { this.partySize = partySize; }

    public DiningZone getPreferredZone() { return preferredZone; }
    public void setPreferredZone(DiningZone preferredZone) { this.preferredZone = preferredZone; }

    public ReservationChannel getChannel() { return channel; }
    public void setChannel(ReservationChannel channel) { this.channel = channel; }

    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }

    public String getTableId() { return tableId; }
    public void setTableId(String tableId) { this.tableId = tableId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }

    public boolean hasTable() {
        return tableId != null && !tableId.isBlank();
    }

    @Override
    public String toString() {
        return code + " " + customerName + " " + time + " (" + partySize + ")";
    }
}
