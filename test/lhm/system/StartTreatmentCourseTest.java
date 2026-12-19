package lhm.system;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import lhm.app.SeedData;
import lhm.appointment.Appointment;
import lhm.appointment.WalkInAppointment;
import lhm.course.TreatmentCourse;
import lhm.model.Channel;
import lhm.model.CourseStatus;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.notification.EmailGateway;
import lhm.notification.SmsGateway;
import lhm.ocl.ConstraintViolationException;
import org.junit.Before;
import org.junit.Test;

/**
 * Integration tests: UC-01 through the LHMPracticeSystem facade, one test per
 * flow of the A1 use case description (main flow, 2a, 3a, 3a.1, 3b, 3b.1,
 * 5a, 5b, 5c, 6a, E1). Each test starts from fresh seed data.
 */
public class StartTreatmentCourseTest {

    private static final double DELTA = 0.001;
    private static final String NEW_PATIENT =
            "Yousef Rahman|1998-07-21|+971500000020|yousef@example.com|5 Palm St|2026-12-21T09:00";
    private static final String EXISTING_PATIENT =
            "Fatima Noor|1990-04-14|+971500000010|" + SeedData.EXISTING_PATIENT_EMAIL + "|12 Marina Walk|2026-12-21T09:00";

    private LHMPracticeSystem system;
    private EmailGateway email;
    private SmsGateway sms;

    @Before
    public void setUp() {
        email = new EmailGateway("smtp.test");
        sms = new SmsGateway("sms.test");
        system = SeedData.load(new LHMPracticeSystem(email, sms));
    }
    
    /** Runs steps 1-3 and returns the PENDING course. */
    private TreatmentCourse startFor(Channel channel, String details) {
        Appointment a = system.requestAppointment(channel, details);
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        system.allocatePractitioner(a.getAppointmentId());
        return c;
    }
    
    @Test
    public void mainFlow_newOnlinePatient_courseActiveAndConfirmed() {
        TreatmentCourse c = startFor(Channel.ONLINE, NEW_PATIENT);
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1", "VAC1"), 7);
        assertEquals(155.0, system.estimateTreatmentCost(c.getCourseId()), DELTA);
        system.recordAgreement(c.getCourseId(), true);
        system.activateCourse(c.getCourseId());
        system.sendNotification(c.getCourseId(), "confirmation");

        assertEquals(CourseStatus.ACTIVE, c.getStatus());           // success end condition
        assertEquals(155.0, c.getAgreedCost(), DELTA);
        assertNotNull(c.getContactPractitioner());
        assertEquals(7, c.getDurationDays());
        assertEquals(1, email.getOutbox().size());                  // confirmation sent
    }

    @Test
    public void step2_existingPatientIsFoundNotRegisteredAgain() {
        Appointment a = system.requestAppointment(Channel.WALK_IN, EXISTING_PATIENT);
        assertEquals("P-EX1", a.getPatient().getPatientId());
        assertTrue(a instanceof WalkInAppointment);
    }

    @Test
    public void alt2a_newPatientIsRegisteredAndHistorySkipped() {
        Appointment a = system.requestAppointment(Channel.ONLINE, NEW_PATIENT);
        Patient p = a.getPatient();
        assertEquals("P1", p.getPatientId());
        assertNull(system.reviewMedicalHistory(p.getPatientId()));
    }

    @Test
    public void alt3a_requestedSlotTaken_nextFreeSlotOffered() {
        startFor(Channel.ONLINE, "One Patient|1990-01-01|+971500000081|one@example.com|a|2026-12-21T09:00");
        startFor(Channel.ONLINE, "Two Patient|1990-01-01|+971500000082|two@example.com|a|2026-12-21T09:00");
        Appointment third = system.requestAppointment(Channel.ONLINE, NEW_PATIENT);
        system.startCourse(third.getAppointmentId());
        Practitioner p = system.allocatePractitioner(third.getAppointmentId());
        assertNotNull(p);
        assertEquals(LocalDateTime.of(2026, 12, 21, 10, 0), third.getDateTime());
    }

    @Test
    public void alt3a1_patientDeclinesAllSlots_noCourseAndReasonLogged() {
        TreatmentCourse c = startFor(Channel.ONLINE, NEW_PATIENT);
        system.declineOfferedSlots(c.getCourseId());
        assertEquals(CourseStatus.CANCELLED, c.getStatus());        // failure end condition
        assertEquals(1, system.getFailureLog().size());
        assertTrue(system.getFailureLog().get(0).contains("3a.1"));
    }

    @Test
    public void alt3b_and_3b1_allergyConflictFoundThenServicesRevised() {
        TreatmentCourse c = startFor(Channel.WALK_IN, EXISTING_PATIENT);
        assertNotNull(system.reviewMedicalHistory("P-EX1"));
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1", "MED1"), 14);
        List<String> conflicts = system.checkAllergies(c.getCourseId());
        assertEquals(1, conflicts.size());
        assertTrue(conflicts.get(0).contains("penicillin"));

        system.reviseServices(c.getCourseId(), Collections.singletonList("MED1"), Collections.singletonList("MED2"));
        assertTrue(system.checkAllergies(c.getCourseId()).isEmpty());
        assertEquals(131.2, system.estimateTreatmentCost(c.getCourseId()), DELTA);
    }

    @Test
    public void ext5a_insuredPatient_surchargeAdded() {
        TreatmentCourse c = startFor(Channel.WALK_IN, EXISTING_PATIENT);
        system.selectServices(c.getCourseId(), Collections.singletonList("CONS1"), 1);
        system.estimateTreatmentCost(c.getCourseId());               // 120
        assertTrue(system.verifyInsuranceCover(c.getCourseId()));
        assertEquals(132.0, c.getEstimatedCost(), DELTA);            // 120 * 1.10
    }

    @Test
    public void ext5a_uninsuredPatient_noSurcharge_patientPays() {
        TreatmentCourse c = startFor(Channel.ONLINE, NEW_PATIENT);
        system.selectServices(c.getCourseId(), Collections.singletonList("CONS1"), 1);
        system.estimateTreatmentCost(c.getCourseId());
        assertFalse(system.verifyInsuranceCover(c.getCourseId()));
        assertEquals(120.0, c.getEstimatedCost(), DELTA);
        assertTrue(c.getAdjustments().isEmpty());
    }

    @Test
    public void ext5b_complexTreatment_specialistAddedAndEstimateRecalculated() {
        TreatmentCourse c = startFor(Channel.WALK_IN, EXISTING_PATIENT);
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1", "OP1"), 10);
        assertEquals(2220.0, system.estimateTreatmentCost(c.getCourseId()), DELTA);
        system.addSpecialist(c.getCourseId(), SeedData.SURGEON_ID);
        system.addSpecialist(c.getCourseId(), SeedData.CONSULTANT_ID);
        assertEquals(2220.0 + 400 + 200, c.getEstimatedCost(), DELTA);
        assertEquals(2, c.getSpecialists().size());
    }

    @Test
    public void ext5c_restart_restartFeeAdded() {
        TreatmentCourse first = startFor(Channel.ONLINE, NEW_PATIENT);
        system.cancelCourse(first.getCourseId(), "patient travelling");
        Appointment again = system.requestAppointment(Channel.ONLINE,
                "Yousef Rahman|1998-07-21|+971500000020|yousef@example.com|5 Palm St|2026-12-28T09:00");
        TreatmentCourse restart = system.restartCourse(again.getAppointmentId(), first.getCourseId());
        system.allocatePractitioner(again.getAppointmentId());
        system.selectServices(restart.getCourseId(), Collections.singletonList("CONS1"), 2);
        system.applyRestartFee(restart.getCourseId());
        assertEquals(120.0 + LHMPracticeSystem.RESTART_FEE, restart.getEstimatedCost(), DELTA);
        assertSame(first, restart.getRestartOf());
    }

    @Test
    public void alt6a_estimateRefused_courseStaysPendingThenCancelled() {
        TreatmentCourse c = startFor(Channel.ONLINE, NEW_PATIENT);
        system.selectServices(c.getCourseId(), Collections.singletonList("CONS1"), 1);
        system.estimateTreatmentCost(c.getCourseId());
        system.recordAgreement(c.getCourseId(), false);
        assertEquals(CourseStatus.PENDING, c.getStatus());
        assertEquals(0.0, c.getAgreedCost(), DELTA);
        system.cancelCourse(c.getCourseId(), "6a patient refused estimate");
        assertEquals(CourseStatus.CANCELLED, c.getStatus());
    }

    @Test(expected = ConstraintViolationException.class)
    public void exceptionE1_patientWithoutContactCannotRegister() {
        try {
            system.requestAppointment(Channel.ONLINE, "No Contact|2000-01-01|||x|2026-12-21T09:00");
        } finally {
            assertEquals(1, system.getFailureLog().size());          // reason logged
        }
    }

    @Test
    public void step8_phoneOnlyPatientIsNotifiedBySms() {
        TreatmentCourse c = startFor(Channel.WALK_IN, "Ahmed Saleh|1965-02-11|+971500000030||9 Creek Rd|2026-12-22T11:00");
        system.selectServices(c.getCourseId(), Collections.singletonList("CONS1"), 3);
        system.estimateTreatmentCost(c.getCourseId());
        system.recordAgreement(c.getCourseId(), true);
        system.activateCourse(c.getCourseId());
        system.sendNotification(c.getCourseId(), "confirmation");
        assertEquals(0, email.getOutbox().size());
        assertEquals(1, sms.getOutbox().size());
    }

    @Test
    public void siteManagerCanListAllCourses() {
        startFor(Channel.ONLINE, NEW_PATIENT);
        startFor(Channel.WALK_IN, EXISTING_PATIENT);
        assertEquals(2, system.listCourses().size());
    }
}