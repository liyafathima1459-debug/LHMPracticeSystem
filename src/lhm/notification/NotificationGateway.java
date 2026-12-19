package lhm.notification;

/**
 * Bridge "Implementor" (A1 Figure 4: «interface» NotificationGateway).
 * A delivery channel that can send any kind of Notification.
 */
public interface NotificationGateway {

    /** Delivers the notification; returns true if it was sent. */
    boolean deliver(Notification n);
}