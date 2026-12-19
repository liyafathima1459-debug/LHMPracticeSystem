package lhm.model;

import java.time.LocalDate;

/** Abstract super-class of all LHM employees (A1: Staff, in italics). */
public abstract class Staff extends Person {

    private final String staffId;

    protected Staff(String staffId, String name, LocalDate dob, String phone, String email) {
        super(name, dob, phone, email);
        this.staffId = staffId;
    }

    public String getStaffId() {
        return staffId;
    }
}
