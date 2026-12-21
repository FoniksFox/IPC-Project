package javafxmlapplication.views.encargado.reservas;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import javafx.scene.Node;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.model.WaitlistStatus;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.views.encargado.listaespera.ListaEsperaController;

public final class MesaLiberada {

    private MesaLiberada() {
    }

    public static void avisar(Node origen, RestaurantData datos, LocalDate dia, LocalTime hora, String mesa, String motivo) {
        if (mesa == null || mesa.isBlank()) {
            return;
        }
        Snapshot s;
        try {
            s = datos.snapshot();
        } catch (IOException e) {
            return;
        }
        AvailabilityService disponibilidad = new AvailabilityService();
        int caben = 0;
        for (WaitlistEntry e : s.waitlist) {
            boolean mismoTurno = e.getDate().equals(dia)
                    && AvailabilityService.sameConfiguredShift(s, dia, hora, e.getDesiredTime());
            if (mismoTurno && e.getStatus() == WaitlistStatus.WAITING
                    && disponibilidad.best(s, e.getDate(), e.getDesiredTime(), e.getPartySize(), e.getZone(), null, e.getId()) != null) {
                caben++;
            }
        }
        String cabecera = "La mesa " + Pantallas.mesaTexto(s.tables, mesa) + " ha quedado libre";
        if (caben == 0) {
            Pantallas.info(origen.getScene().getWindow(), cabecera,
                    motivo + "\nNo hay ninguna solicitud de la lista de espera de este turno que quepa.");
            return;
        }
        boolean ir = Pantallas.elegir(origen.getScene().getWindow(), cabecera,
                motivo + "\nHay " + caben + (caben == 1 ? " solicitud en la lista de espera que cabe"
                        : " solicitudes en la lista de espera que caben") + " en las mesas libres.",
                "Ver la lista de espera", "Ahora no");
        if (ir) {
            Pantallas.<ListaEsperaController>irEnMarcoEncargado(
                    origen, Pantallas.LISTA_ESPERA, c -> c.mostrar(dia, hora, mesa, motivo, null));
        }
    }
}
