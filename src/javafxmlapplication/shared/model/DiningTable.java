package javafxmlapplication.shared.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Mesa del restaurante. Se identifica por un código corto (M1, T3...).
 */
public class DiningTable {

    private String id;
    private DiningZone zone;
    private int capacity;
    /** Códigos de las mesas adyacentes, de la misma zona, con las que se puede unir. */
    private List<String> joinableWith = new ArrayList<>();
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

    public List<String> getJoinableWith() { return joinableWith; }
    public void setJoinableWith(List<String> joinableWith) {
        this.joinableWith = joinableWith == null ? new ArrayList<>() : joinableWith;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return id + " (" + capacity + " pers.)";
    }
}
