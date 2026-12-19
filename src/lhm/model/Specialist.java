package lhm.model;

import java.time.LocalDate;
import lhm.course.TreatmentCourse;

/**
 * Surgeon or consultant added to a complex course (A1: Specialist,
 * "involves" 0..* -- 0..* TreatmentCourse). Inherits from Practitioner,
 * so a specialist can also be a contact practitioner.
 */
public class Specialist extends Practitioner {

    private final SpecialistRole role;

    public Specialist(String staffId, String name, LocalDate dob, String phone, String email,
                      String speciality, SpecialistRole role) {
        super(staffId, name, dob, phone, email, speciality);
        this.role = role;
    }

    /** Joins the course; the course checks the OCL rules (BR09). */
    public void joinCourse(TreatmentCourse c) {
        c.addSpecialist(this);
    }

    public SpecialistRole getRole() {
        return role;
    }
}