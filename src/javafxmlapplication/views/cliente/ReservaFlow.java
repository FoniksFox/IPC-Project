package javafxmlapplication.views.cliente;

import java.io.IOException;
import java.time.LocalTime;
import java.util.List;
import java.util.StringJoiner;
import javafx.scene.Node;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.NoTableAvailableException;
import javafxmlapplication.shared.service.PaymentReceipt;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.views.cliente.dialogos.ConfirmaReservaController;

/** Pasos que comparten varias pantallas del cliente al terminar una reserva. */
public final class ReservaFlow {

    private ReservaFlow() {
    }

    /**
     * Enseña «Confirma tu reserva» con el resumen y, si el cliente confirma, guarda la reserva
     * (nueva o desde la lista de espera) y muestra el mensaje final con el código.
     *
     * @return true si la reserva ha quedado guardada
     */
    public static boolean confirmAndSave(Node owner, BookingRequest req, PaymentReceipt receipt) {
        ReservationService service = new ReservationService(ClienteSession.DATA);
        try {
            String code = service.nextCode();
            ClienteSession.Dialog<ConfirmaReservaController> d =
                    ClienteSession.dialog(owner, "ConfirmaReserva.fxml");
            d.controller.setData(req, code, receipt);
            d.stage.showAndWait();
            if (!d.controller.isConfirmed()) {
                return false;
            }
            Reservation saved;
            if (ClienteSession.waitlistEntryId != null) {
                saved = service.confirmFromWaitlist(ClienteSession.waitlistEntryId, code, receipt != null);
            } else {
                saved = service.confirm(req, code, receipt != null);
            }
            ClienteSession.info(owner, "Reserva confirmada",
                    "Tu reserva está confirmada.\n\n"
                     + "Código de reserva: " + saved.getCode() + "\n"
                     + ClienteSession.longDate(saved.getDate()) + " a las " + saved.getTime() + ", "
                     + saved.getPartySize() + " personas.\n\n"
                     + "Si necesitas cambiarla, desde Inicio pulsa «Mis reservas» y después «Modificar».\n\n"
                     + "Te hemos enviado la confirmación por SMS y te recordaremos la reserva el mismo día.");
            ClienteSession.clearBooking();
            return true;
        } catch (NoTableAvailableException e) {
            String msg = e.getMessage() != null ? e.getMessage()
                    : "Mientras confirmabas se ha ocupado la última mesa libre para esa hora. Elige otra hora.";
            ClienteSession.error(owner, msg);
            return false;
        } catch (IOException e) {
            ClienteSession.error(owner, "No se ha podido guardar la reserva: " + e.getMessage());
            return false;
        }
    }

    /** Texto con los turnos, zonas y horas que siguen libres ese día para el grupo. */
    public static String freeSlotsText(List<AvailabilityService.FreeSlot> slots) {
        if (slots.isEmpty()) {
            return "Ese día ya no queda ninguna mesa libre para ese número de personas.";
        }
        StringJoiner lines = new StringJoiner("\n");
        for (AvailabilityService.FreeSlot slot : slots) {
            StringJoiner zones = new StringJoiner(" y ");
            for (DiningZone z : slot.zones) {
                zones.add(ClienteSession.zoneLabel(z).toLowerCase());
            }
            LocalTime first = slot.times.get(0);
            LocalTime last = slot.times.get(slot.times.size() - 1);
            lines.add("• " + slot.shift.getName() + " (" + first + " a " + last + "): " + zones);
        }
        return lines.toString();
    }
}
