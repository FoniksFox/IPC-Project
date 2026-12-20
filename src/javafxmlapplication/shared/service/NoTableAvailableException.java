package javafxmlapplication.shared.service;

/**
 * No hay mesa libre para los datos pedidos (o la oferta de la lista de espera ya no es válida).
 * El mensaje se puede mostrar tal cual al cliente.
 */
public class NoTableAvailableException extends Exception {

    private static final long serialVersionUID = 1L;

    public NoTableAvailableException() {
        super("No hay ninguna mesa libre para esa fecha, hora y número de personas.");
    }

    public NoTableAvailableException(String message) {
        super(message);
    }
}