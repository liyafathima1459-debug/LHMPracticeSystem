package lhm.appointment;

import java.time.LocalDateTime;
import lhm.course.TreatmentCourse;
import lhm.model.AppointmentStatus;
import lhm.model.Channel;
import lhm.model.Patient;
import lhm.ocl.Ocl;

/**
 * Abstract appointment request (A1: Appointment, in italics).
 * A1 relationships: Patient "makes" 1 -- 0..* Appointment,
 *                   Appointment "begins" 1 -- 0..1 TreatmentCourse.
 */
public abstract class Appointment {

    private final String appointmentId;
    private LocalDateTime dateTime;
    private AppointmentStatus status = AppointmentStatus.REQUESTED;
    private final Channel channel;
    private final Patient patient;
    private TreatmentCourse course; // 0..1

    protected Appointment(String appointmentId, Patient patient, LocalDateTime dateTime, Channel channel) {
        Ocl.pre("BR10", patient != null, "an appointment needs a patient");
        Ocl.pre("BR10", dateTime != null, "an appointment needs a date and time");
        this.appointmentId = appointmentId;
        this.patient = patient;
        this.dateTime = dateTime;
        this.channel = channel;
    }

    /** Moves the appointment to another slot (alternative flow 3a). */
    public void modify(LocalDateTime newDateTime) {
        Ocl.pre("BR10", newDateTime != null, "new date and time must not be null");
        this.dateTime = newDateTime;
    }

    public void confirm() {
        status = AppointmentStatus.CONFIRMED;
    }

    public void cancel() {
        status = AppointmentStatus.CANCELLED;
    }

    /**
     * Links the course this appointment begins.
     * OCL BR13: context Appointment inv: self.course->size() <= 1
     */
    public void setCourse(TreatmentCourse c) {
        Ocl.multiplicity("BR13", (course == null ? 0 : 1) + 1, 0, 1, "Appointment.course");
        this.course = c;
    }

    /** Short description of how the request came in (overridden by subclasses). */
    public abstract String describeOrigin();

    public String getAppointmentId() { return appointmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public AppointmentStatus getStatus() { return status; }
    public Channel getChannel() { return channel; }
    public Patient getPatient() { return patient; }
    public TreatmentCourse getCourse() { return course; }
}