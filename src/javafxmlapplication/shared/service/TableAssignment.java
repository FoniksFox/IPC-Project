package javafxmlapplication.shared.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;

/**
 * Mesa o pareja de mesas unidas que se le asigna a una reserva.
 * Dos mesas unidas se guardan en la reserva como "M3+M4", igual que en el plano de sala.
 */
public final class TableAssignment {

    private final List<DiningTable> tables;

    public TableAssignment(DiningTable... tables) {
        this.tables = Collections.unmodifiableList(Arrays.asList(tables));
    }

    public List<DiningTable> getTables() {
        return tables;
    }

    /** Suma de los aforos de las mesas. */
    public int capacity() {
        return tables.stream().mapToInt(DiningTable::getCapacity).sum();
    }

    /** Código para guardar en la reserva: "M5" o "M3+M4". */
    public String id() {
        return tables.stream()
                .flatMap(t -> t.isCombination() ? t.getComponentIds().stream() : java.util.stream.Stream.of(t.getId()))
                .collect(Collectors.joining("+"));
    }

    /** Texto para mostrar: "M5" o "M3 y M4". */
    public String label() {
        return tables.stream().map(DiningTable::getDisplayId).collect(Collectors.joining(" y "));
    }

    public DiningZone zone() {
        return tables.get(0).getZone();
    }

    @Override
    public String toString() {
        return id() + " (" + capacity() + " pers.)";
    }
}
