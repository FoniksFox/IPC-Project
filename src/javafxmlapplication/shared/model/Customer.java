package javafxmlapplication.shared.model;

/**
 * Cliente del restaurante. Se identifica por su teléfono.
 * El correo se guarda aparte (data/clientes.csv) porque el fichero de reservas no tiene esa columna.
 */
public class Customer {

    private String name;
    private String phone;
    private String email = "";

    public Customer() {
    }

    public Customer(String name, String phone, String email) {
        this.name = name;
        this.phone = phone;
        this.email = email == null ? "" : email;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? "" : email; }

    @Override
    public String toString() {
        return name + " (" + phone + ")";
    }
}
