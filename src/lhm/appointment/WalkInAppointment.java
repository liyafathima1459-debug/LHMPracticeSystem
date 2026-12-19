package lhm.appointment;

import java.time.LocalDateTime;
import lhm.model.Channel;
import lhm.model.Patient;
import lhm.model.Receptionist;

/** Request entered by the receptionist for a patient at the desk (A1: WalkInAppointment). */
public class WalkInAppointment extends Appointment {

    private final LocalDateTime arrivalTime;
    private final Receptionist registeredBy;

    public WalkInAppointment(String appointmentId, Patient patient, LocalDateTime arrivalTime,
                             Receptionist registeredBy) {
        super(appointmentId, patient, arrivalTime, Channel.WALK_IN);
        this.arrivalTime = arrivalTime;
        this.registeredBy = registeredBy;
    }

    @Override
    public String describeOrigin() {
        return "walk-in at " + arrivalTime + " entered by " + registeredBy.getName();
    }

    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public Receptionist getRegisteredBy() { return registeredBy; }
}
