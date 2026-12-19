package lhm.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Concrete implementor: SMS channel (simulated, like EmailGateway). */
public class SmsGateway implements NotificationGateway {

    private final String smsProvider;
    private final List<String> outbox = new ArrayList<String>();

    public SmsGateway(String smsProvider) {
        this.smsProvider = smsProvider;
    }

    @Override
    public boolean deliver(Notification n) {
        String to = n.getRecipient().getPhone();
        if (to == null) {
            return false;
        }
        String line = "SMS via " + smsProvider + " to " + to + ": " + n.getMessage();
        outbox.add(line);
        System.out.println("  " + line);
        return true;
    }

    public List<String> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }
}