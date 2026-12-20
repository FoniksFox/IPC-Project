package javafxmlapplication.shared.service;

/**
 * Comprobaciones de los datos que escribe el cliente. Cada método devuelve el mensaje de error,
 * escrito para el cliente y explicando cómo continuar, o null si el dato es correcto.
 */
public final class ClientValidation {

    /** Máximo de personas en una sola reserva. */
    public static final int MAX_PARTY = 20;

    private ClientValidation() {
    }

    public static String nameError(String name) {
        return name == null || name.isBlank() ? "Escribe tu nombre para poder hacer la reserva." : null;
    }

    public static String emailError(String email) {
        if (email == null || !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "Escribe un correo válido, por ejemplo nombre@correo.es.";
        }
        return null;
    }

    public static String phoneError(String phone) {
        if (normalizePhone(phone).length() != 9) {
            return "Escribe un teléfono de 9 cifras, por ejemplo 612345678.";
        }
        return null;
    }

    public static String partyError(String text) {
        Integer n = parseParty(text);
        if (n == null || n < 1 || n > MAX_PARTY) {
            return "Indica cuántas personas venís, un número entre 1 y " + MAX_PARTY + ".";
        }
        return null;
    }

    /** Número de comensales escrito por el cliente, o null si no es un número entero. */
    public static Integer parseParty(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Deja solo las 9 cifras del teléfono: quita espacios, guiones y el prefijo +34. */
    public static String normalizePhone(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("[^0-9]", "");
        if (digits.length() == 11 && digits.startsWith("34")) {
            digits = digits.substring(2);
        }
        return digits;
    }
}