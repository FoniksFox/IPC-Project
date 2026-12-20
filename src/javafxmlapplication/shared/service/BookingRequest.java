package javafxmlapplication.shared.service;

import java.time.LocalDate;
import java.time.LocalTime;
import javafxmlapplication.shared.model.DiningZone;

/**
 * Datos de una reserva que el cliente está preparando y que todavía no se ha guardado.
 * Viaja de pantalla en pantalla (Reservar, Pago de señal, Confirma tu reserva).
 */
public class BookingRequest {

    private String name = "";
    private String phone = "";
    private String email = "";
    private LocalDate date;
    private LocalTime time;
    private int partySize;
    /** Zona pedida, o null si le da igual («Cualquiera»). */
    private DiningZone zone;

    public BookingRequest() {
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name.trim(); }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone == null ? "" : phone.trim(); }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? "" : email.trim(); }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }

    public int getPartySize() { return partySize; }
    public void setPartySize(int partySize) { this.partySize = partySize; }

    public DiningZone getZone() { return zone; }
    public void setZone(DiningZone zone) { this.zone = zone; }

    @Override
    public String toString() {
        return name + " " + date + " " + time + " (" + partySize + ")";
    }
}