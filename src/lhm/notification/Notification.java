package lhm.notification;

import java.time.LocalDateTime;
import lhm.course.TreatmentCourse;
import lhm.model.Person;
import lhm.ocl.Ocl;

/**
 * Bridge "Abstraction" (A1 Figure 4: abstract Notification).
 * Holds a reference to a NotificationGateway (the bridge), so the kind of
 * message (patient / practitioner) and the delivery channel (e-mail / SMS)
 * vary independently: m + n classes instead of m x n.
 *
 * send() is a template method: the fixed steps live here, and only
 * buildMessage() is left to the subclasses.
 */
public abstract class Notification {

    private final Person recipient;          // "sent to" 0..* -- 1 Person
    private final NotificationGateway gateway; // the bridge
    private String message;
    private LocalDateTime sentAt;
    private boolean delivered;

    protected Notification(Person recipient, NotificationGateway gateway) {
        Ocl.pre("BR10", recipient != null && gateway != null, "recipient and gateway are required");
        this.recipient = recipient;
        this.gateway = gateway;
    }

    /** Builds the text, stamps the time and hands the message to the gateway. */
    public boolean send(TreatmentCourse c) {
        Ocl.pre("BR10", c != null, "course must not be null");
        message = buildMessage(c);
        sentAt = LocalDateTime.now();
        delivered = gateway.deliver(this);
        c.recordNotification(this);
        return delivered;
    }

    /** Each kind of notification writes its own text. */
    protected abstract String buildMessage(TreatmentCourse c);

    public String getMessage() { return message; }
    public LocalDateTime getSentAt() { return sentAt; }
    public boolean isDelivered() { return delivered; }
    public Person getRecipient() { return recipient; }
    public NotificationGateway getGateway() { return gateway; }
}