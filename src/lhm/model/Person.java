package lhm.model;

import java.time.LocalDate;

/**
 * Abstract super-class of every human in the system (A1: Person, in italics).
 * Holds the contact details that notifications need.
 *
 * OCL BR01 (invariant):
 *   context Person inv hasContact:
 *     self.name.size() > 0 and (self.email <> null or self.phone <> null)
 */
public abstract class Person {

    private String name;
    private LocalDate dob;
    private String phone;
    private String email;

    protected Person(String name, LocalDate dob, String phone, String email) {
        this.name = name;
        this.dob = dob;
        this.phone = emptyToNull(phone);
        this.email = emptyToNull(email);
        checkInvariant();
    }

    /** Returns e-mail if present, otherwise phone (used to pick a gateway). */
    public String getContactDetails() {
        return email != null ? email : phone;
    }

    public String getName() { return name; }
    public LocalDate getDob() { return dob; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }

    public void setPhone(String phone) {
        this.phone = emptyToNull(phone);
        checkInvariant();
    }

    public void setEmail(String email) {
        this.email = emptyToNull(email);
        checkInvariant();
    }

    private void checkInvariant() {
        lhm.ocl.Ocl.inv("BR01", name != null && !name.trim().isEmpty(), "person name must not be empty");
        lhm.ocl.Ocl.inv("BR01", email != null || phone != null, "person needs an e-mail or a phone number");
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + name + ")";
    }
}