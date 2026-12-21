package javafxmlapplication.shared.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Mesa del restaurante. Se identifica por un código corto (M1, T3...).
 */
public class DiningTable {

    private String id;
    private DiningZone zone;
    private int capacity;
    private String description = "";
    /** Códigos de las mesas originales si esta mesa es una unión configurada. */
    private List<String> componentIds = new ArrayList<>();
    /** Unión efectiva desde esta fecha (inclusive); null means no lower bound. */
    private LocalDate validFrom;
    /** Unión effective through this date (inclusive); null means no upper bound. */
    private LocalDate validUntil;
    private boolean active = true;

    public DiningTable() {
    }

    public DiningTable(String id, DiningZone zone, int capacity) {
        this.id = id;
        this.zone = zone;
        this.capacity = capacity;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public DiningZone getZone() { return zone; }
    public void setZone(DiningZone zone) { this.zone = zone; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }

    public java.util.List<String> getComponentIds() { return componentIds; }
    public void setComponentIds(List<String> componentIds) {
        this.componentIds = componentIds == null ? new ArrayList<>() : new ArrayList<>(componentIds);
    }

    public LocalDate getValidFrom() { return validFrom; }
    public void setValidFrom(LocalDate validFrom) { this.validFrom = validFrom; }

    public LocalDate getValidUntil() { return validUntil; }
    public void setValidUntil(LocalDate validUntil) { this.validUntil = validUntil; }

    public boolean isActiveOn(LocalDate date) {
        return active && (validFrom == null || !date.isBefore(validFrom))
                && (validUntil == null || !date.isAfter(validUntil));
    }

    public boolean isCombination() { return !componentIds.isEmpty(); }

    public String getDisplayId() {
        return isCombination() ? String.join("+", componentIds) : id;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return getDisplayId() + " (" + capacity + " pers.)";
    }
}
