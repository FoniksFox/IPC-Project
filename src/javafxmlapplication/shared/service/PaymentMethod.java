package javafxmlapplication.shared.service;

/** Formas de pagar la señal. */
public enum PaymentMethod {
    BIZUM("Bizum"),
    CARD("Tarjeta bancaria");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    /** Nombre que ve el cliente. */
    public String getLabel() {
        return label;
    }
}