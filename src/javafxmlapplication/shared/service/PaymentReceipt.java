package javafxmlapplication.shared.service;

/**
 * Justificante de un pago simulado. Solo guarda lo que se puede mostrar en el resumen:
 * los datos bancarios completos (caducidad, CVV, número entero) nunca se conservan.
 */
public final class PaymentReceipt {

    private final PaymentMethod method;
    private final double amount;
    /** Tarjeta con solo los 4 últimos dígitos ("xxxx-xxxx-xxxx-1234"); null si se pagó con Bizum. */
    private final String maskedCard;
    /** Titular de la tarjeta; null si se pagó con Bizum. */
    private final String holder;

    PaymentReceipt(PaymentMethod method, double amount, String maskedCard, String holder) {
        this.method = method;
        this.amount = amount;
        this.maskedCard = maskedCard;
        this.holder = holder;
    }

    public PaymentMethod getMethod() { return method; }
    public double getAmount() { return amount; }
    public String getMaskedCard() { return maskedCard; }
    public String getHolder() { return holder; }
}