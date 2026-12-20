package javafxmlapplication.shared.service;

import java.time.LocalDate;

/**
 * Pago simulado de la señal. Valida los datos de la tarjeta, pero no se conecta a ningún banco
 * ni guarda nada: solo devuelve un justificante con la tarjeta enmascarada.
 */
public class PaymentService {

    /**
     * Comprueba los datos de la tarjeta.
     *
     * @return el primer error, escrito para el cliente, o null si todo es correcto
     */
    public String cardError(String number, String holder, String expiry, String cvv, LocalDate today) {
        String digits = digitsOf(number);
        if (digits.length() < 13 || digits.length() > 19) {
            return "El número de tarjeta debe tener entre 13 y 19 cifras. Revísalo y vuelve a intentarlo.";
        }
        if (holder == null || holder.isBlank()) {
            return "Escribe el nombre del titular tal y como aparece en la tarjeta.";
        }
        if (!expiryIsValid(expiry, today)) {
            return "La caducidad debe tener el formato MM/YY (por ejemplo 09/28) y no estar vencida.";
        }
        String cvvDigits = digitsOf(cvv);
        if (cvv == null || !cvv.trim().equals(cvvDigits) || cvvDigits.length() < 3 || cvvDigits.length() > 4) {
            return "El CVV son los 3 o 4 números que aparecen detrás de la tarjeta.";
        }
        return null;
    }

    /** Realiza el pago simulado con tarjeta. Hay que haber comprobado antes los datos con {@link #cardError}. */
    public PaymentReceipt payWithCard(double amount, String number, String holder) {
        return new PaymentReceipt(PaymentMethod.CARD, amount, maskCard(number), holder.trim());
    }

    /** Realiza el pago simulado con Bizum. */
    public PaymentReceipt payWithBizum(double amount) {
        return new PaymentReceipt(PaymentMethod.BIZUM, amount, null, null);
    }

    /** "4111 1111 1111 1234" pasa a "xxxx-xxxx-xxxx-1234": solo se ven los 4 últimos dígitos. */
    public static String maskCard(String number) {
        String digits = digitsOf(number);
        String last = digits.length() >= 4 ? digits.substring(digits.length() - 4) : digits;
        return "xxxx-xxxx-xxxx-" + last;
    }

    private static boolean expiryIsValid(String expiry, LocalDate today) {
        if (expiry == null || !expiry.trim().matches("\\d{2}/\\d{2}")) {
            return false;
        }
        int month = Integer.parseInt(expiry.trim().substring(0, 2));
        int year = 2000 + Integer.parseInt(expiry.trim().substring(3, 5));
        if (month < 1 || month > 12) {
            return false;
        }
        return !java.time.YearMonth.of(year, month).isBefore(java.time.YearMonth.from(today));
    }

    private static String digitsOf(String text) {
        return text == null ? "" : text.replaceAll("[^0-9]", "");
    }
}