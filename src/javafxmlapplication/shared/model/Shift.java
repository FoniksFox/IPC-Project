package javafxmlapplication.shared.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * Turno de servicio del restaurante (comida, cena...).
 * Los clientes solo pueden reservar a horas que caen dentro de un turno activo.
 */
public class Shift {

    private String name;
    private LocalTime start;
    private LocalTime end;
    /** Días de la semana en los que se da el turno. */
    private Set<DayOfWeek> days = EnumSet.allOf(DayOfWeek.class);
    private boolean active = true;

    public Shift() {
    }

    public Shift(String name, LocalTime start, LocalTime end) {
        this.name = name;
        this.start = start;
        this.end = end;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalTime getStart() { return start; }
    public void setStart(LocalTime start) { this.start = start; }

    public LocalTime getEnd() { return end; }
    public void setEnd(LocalTime end) { this.end = end; }

    public Set<DayOfWeek> getDays() { return days; }
    public void setDays(Set<DayOfWeek> days) {
        this.days = EnumSet.noneOf(DayOfWeek.class);
        if (days != null) {
            this.days.addAll(days);
        }
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** Cierto si el turno está activo y se da en el día de la semana de esa fecha. */
    public boolean appliesTo(LocalDate date) {
        return active && days.contains(date.getDayOfWeek());
    }

    /** Cierto si la hora cae dentro del turno (el inicio cuenta, el fin no). */
    public boolean contains(LocalTime time) {
        return !time.isBefore(start) && time.isBefore(end);
    }

    @Override
    public String toString() {
        return name + " " + start + "-" + end;
    }
}
