package lhm.notification;

import java.time.LocalDateTime;
import lhm.course.TreatmentCourse;
import lhm.model.Patient;

/** Refined abstraction: confirmation sent to the patient (step 8). */
public class PatientNotification extends Notification {

    private final LocalDateTime appointmentSlot;

    public PatientNotification(Patient patient, NotificationGateway gateway, LocalDateTime appointmentSlot) {
        super(patient, gateway);
        this.appointmentSlot = appointmentSlot;
    }

    @Override
    protected String buildMessage(TreatmentCourse c) {
        return String.format("Dear %s, your treatment course %s is now %s. Practitioner: %s. "
                + "Appointment: %s. Duration: %d days. Agreed cost: GBP %.2f.",
                getRecipient().getName(), c.getCourseId(), c.getStatus(),
                c.getContactPractitioner().getName(), appointmentSlot,
                c.getDurationDays(), c.getAgreedCost());
    }

    public LocalDateTime getAppointmentSlot() {
        return appointmentSlot;
    }
}