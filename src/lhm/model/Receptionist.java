package lhm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lhm.appointment.WalkInAppointment;

/**
 * Enters walk-in requests on behalf of the patient (A1 actor Receptionist).
 * A1 relationship: Receptionist "registers" 0..* WalkInAppointment.
 */
public class Receptionist extends Staff {

    public Receptionist(String staffId, String name, LocalDate dob, String phone, String email) {
        super(staffId, name, dob, phone, email);
    }

    /** Creates the walk-in appointment for a patient who is at the desk. */
    public WalkInAppointment registerWalkIn(String appointmentId, Patient patient, LocalDateTime arrivalTime) {
        return new WalkInAppointment(appointmentId, patient, arrivalTime, this);
    }
}
