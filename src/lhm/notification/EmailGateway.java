package lhm.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete implementor: e-mail channel. The SMTP call is simulated by
 * printing and keeping an outbox, so the system runs without a mail server
 * and tests can check what was sent.
 */
public class EmailGateway implements NotificationGateway {

    private final String smtpHost;
    private final List<String> outbox = new ArrayList<String>();

    public EmailGateway(String smtpHost) {
        this.smtpHost = smtpHost;
    }

    @Override
    public boolean deliver(Notification n) {
        String to = n.getRecipient().getEmail();
        if (to == null) {
            return false; // cannot e-mail someone with no address
        }
        String line = "EMAIL via " + smtpHost + " to " + to + ": " + n.getMessage();
        outbox.add(line);
        System.out.println("  " + line);
        return true;
    }

    public List<String> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }
}
