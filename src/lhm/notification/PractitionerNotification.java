package lhm.notification;

import lhm.course.TreatmentCourse;
import lhm.model.Practitioner;

/** Refined abstraction: message to a practitioner allocated to or invited into a course. */
public class PractitionerNotification extends Notification {

    private final boolean urgent;

    public PractitionerNotification(Practitioner practitioner, NotificationGateway gateway, boolean urgent) {
        super(practitioner, gateway);
        this.urgent = urgent;
    }

    @Override
    protected String buildMessage(TreatmentCourse c) {
        return (urgent ? "[URGENT] " : "") + String.format(
                "Dr %s, you are involved in course %s for patient %s (%d services, status %s).",
                getRecipient().getName(), c.getCourseId(), c.getPatient().getName(),
                c.getServices().size(), c.getStatus());
    }

    public boolean isUrgent() {
        return urgent;
    }
}
