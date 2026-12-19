package lhm.notification;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lhm.appointment.OnlineAppointment;
import lhm.course.Consultation;
import lhm.course.TreatmentCourse;
import lhm.model.Patient;
import lhm.model.Practitioner;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the Bridge pattern from A1 Task 4: the same Notification kind works
 * with either gateway, and the same gateway works with either Notification kind.
 */
public class NotificationBridgeTest {

    private EmailGateway email;
    private SmsGateway sms;
    private Patient patient;
    private Practitioner gp;
    private TreatmentCourse course;

    @Before
    public void setUp() {
        email = new EmailGateway("smtp.test");
        sms = new SmsGateway("sms.test");
        patient = new Patient("P1", "Rana Aziz", LocalDate.of(1991, 1, 1), "+971500000055",
                "rana@example.com", "addr");
        gp = new Practitioner("D1", "Amira Khan", LocalDate.of(1980, 1, 1), "+971500000002",
                "amira@lhm.co.uk", "GP");
        course = new TreatmentCourse("C1",
                new OnlineAppointment("A1", patient, LocalDateTime.of(2026, 12, 21, 9, 0), "W1"));
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 30));
    }

    @Test
    public void patientNotificationGoesThroughEmailGateway() {
        Notification n = new PatientNotification(patient, email, LocalDateTime.of(2026, 12, 21, 9, 0));
        assertTrue(n.send(course));
        assertEquals(1, email.getOutbox().size());
        assertTrue(email.getOutbox().get(0).contains("rana@example.com"));
        assertTrue(n.getMessage().startsWith("Dear Rana Aziz"));
        assertNotNull(n.getSentAt());
    }

    @Test
    public void samePatientNotificationCanUseSmsGatewayInstead() {
        Notification n = new PatientNotification(patient, sms, LocalDateTime.of(2026, 12, 21, 9, 0));
        assertTrue(n.send(course));
        assertEquals(0, email.getOutbox().size());
        assertTrue(sms.getOutbox().get(0).contains("+971500000055"));
    }

    @Test
    public void practitionerNotificationUsesSameGatewayClass() {
        Notification n = new PractitionerNotification(gp, email, true);
        n.send(course);
        assertTrue(n.getMessage().startsWith("[URGENT] Dr Amira Khan"));
        assertSame(email, n.getGateway());
    }

    @Test
    public void gatewayReportsFailureWhenRecipientHasNoAddressForThatChannel() {
        Patient phoneOnly = new Patient("P2", "Phone Only", LocalDate.of(1990, 1, 1), "+971500000066", null, "a");
        Notification n = new PatientNotification(phoneOnly, email, LocalDateTime.now());
        assertFalse(n.send(course));
        assertFalse(n.isDelivered());
    }

    @Test
    public void everySentNotificationIsRecordedOnTheCourse() {
        new PatientNotification(patient, email, LocalDateTime.now()).send(course);
        new PractitionerNotification(gp, sms, false).send(course);
        assertEquals(2, course.getNotifications().size());
    }
}