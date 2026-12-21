package javafxmlapplication.views.cliente.dialogos;

import java.io.IOException;
import java.time.LocalDateTime;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.service.DepositService;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.views.cliente.ClienteSession;

/** Ventana «¿Cancelar Reserva?»: muestra los datos afectados y qué pasa con la señal antes de cancelar. */
public class CancelarReservaController {

    @FXML private Button closeButton;
    @FXML private Label summaryLabel;
    @FXML private Label depositLabel;

    private Reservation reservation;
    private boolean cancelled;

    public void setData(Reservation r) {
        this.reservation = r;
        summaryLabel.setText("Reserva " + r.getCode() + " a nombre de " + r.getCustomerName() + "\n"
                + ClienteSession.longDate(r.getDate()) + " a las " + r.getTime() + "\n"
                + r.getPartySize() + " personas · " + ClienteSession.zoneLabel(r.getPreferredZone()));
        if (!DepositService.isPaid(r)) {
            depositLabel.setText("Esta reserva no tiene señal.");
            return;
        }
        try {
            DepositPolicy policy = ClienteSession.DATA.snapshot().policy;
            double amount = policy.getAmountPerPerson() * r.getPartySize();
            boolean refundable = policy.isRefundable(LocalDateTime.of(r.getDate(), r.getTime()),
                    ClienteSession.DATA.now());
            depositLabel.setText(refundable
                    ? "Pagaste una señal de " + ClienteSession.euros(amount) + ". Como faltan más de "
                      + policy.getCancellationHours() + " horas, se te devolverá entera."
                    : "Pagaste una señal de " + ClienteSession.euros(amount) + ". Como faltan menos de "
                      + policy.getCancellationHours() + " horas, la señal no se devuelve.");
        } catch (IOException e) {
            depositLabel.setText("Esta reserva tiene señal pagada.");
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    @FXML
    private void onSi(ActionEvent event) {
        try {
            ReservationService.CancellationResult result =
                    new ReservationService(ClienteSession.DATA).cancel(reservation.getCode());
            cancelled = true;
            String text = "Tu reserva " + reservation.getCode() + " está cancelada.";
            if (result.depositPaid) {
                text += result.refundable
                        ? "\nTe devolveremos la señal de " + ClienteSession.euros(result.amount) + "."
                        : "\nLa señal de " + ClienteSession.euros(result.amount) + " no se devuelve.";
            }
            ClienteSession.info(closeButton, "Reserva cancelada", text);
            ClienteSession.close(closeButton);
        } catch (IOException | IllegalStateException e) {
            ClienteSession.error(closeButton, e.getMessage());
        }
    }

    @FXML
    private void onNo(ActionEvent event) {
        ClienteSession.close(closeButton);
    }
}
