package lhm.appointment;

import java.time.LocalDateTime;
import lhm.model.Channel;
import lhm.model.Patient;

/** Request placed by the patient through the web portal (A1: OnlineAppointment). */
public class OnlineAppointment extends Appointment {

    private final String bookingId;
    private final LocalDateTime preferredDateTime;

    public OnlineAppointment(String appointmentId, Patient patient, LocalDateTime preferredDateTime,
                             String bookingId) {
        super(appointmentId, patient, preferredDateTime, Channel.ONLINE);
        this.bookingId = bookingId;
        this.preferredDateTime = preferredDateTime;
    }

    @Override
    public String describeOrigin() {
        return "online booking " + bookingId + " for " + preferredDateTime;
    }

    public String getBookingId() { return bookingId; }
    public LocalDateTime getPreferredDateTime() { return preferredDateTime; }
}