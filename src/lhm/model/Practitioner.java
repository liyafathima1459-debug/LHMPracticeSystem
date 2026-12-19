package lhm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * A doctor who can be the contact practitioner of a course
 * (A1: Practitioner, "contact practitioner" 1 -- 0..* TreatmentCourse).
 * Booked slots are encapsulated; only isAvailable/book change or read them.
 */
public class Practitioner extends Staff {

    private final String speciality;
    private final Set<LocalDateTime> bookedSlots = new HashSet<LocalDateTime>();

    public Practitioner(String staffId, String name, LocalDate dob, String phone, String email,
                        String speciality) {
        super(staffId, name, dob, phone, email);
        this.speciality = speciality;
    }

    public boolean isAvailable(LocalDateTime slot) {
        return !bookedSlots.contains(slot);
    }

    /** Books a slot; used by the system once the practitioner is allocated. */
    public void book(LocalDateTime slot) {
        bookedSlots.add(slot);
    }

    public String getSpeciality() {
        return speciality;
    }
}