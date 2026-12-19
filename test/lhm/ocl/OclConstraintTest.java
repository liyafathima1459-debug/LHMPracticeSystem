package lhm.ocl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import lhm.app.SeedData;
import lhm.appointment.Appointment;
import lhm.appointment.OnlineAppointment;
import lhm.course.Consultation;
import lhm.course.CostAdjustment;
import lhm.course.InsuranceSurcharge;
import lhm.course.Medicine;
import lhm.course.RestartFee;
import lhm.course.TreatmentCourse;
import lhm.model.Channel;
import lhm.model.CourseStatus;
import lhm.model.InsurancePolicy;
import lhm.model.Insurer;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.system.LHMPracticeSystem;
import org.junit.Before;
import org.junit.Test;

/**
 * One or more tests per OCL rule BR01-BR15. Every test checks the rule id on
 * the exception, so a failure points straight at the OCL statement in the report.
 * Pass and fail cases are both covered: a rule is only verified if the valid
 * case is accepted AND the invalid case is rejected.
 */
public class OclConstraintTest {

    private static final double DELTA = 0.001;
    private LHMPracticeSystem system;
    private Patient patient;
    private Practitioner gp;

    @Before
    public void setUp() {
        system = SeedData.newSystem();
        patient = new Patient("P1", "Test Patient", LocalDate.of(1990, 1, 1), "+971500000099",
                "t@example.com", "addr");
        gp = new Practitioner("D9", "Doc", LocalDate.of(1980, 1, 1), null, "doc@lhm.co.uk", "GP");
    }

    /** Helper: asserts that the code breaks the given rule. */
    private static void assertBreaks(String ruleId, org.junit.function.ThrowingRunnable code) {
        ConstraintViolationException ex = assertThrows(ConstraintViolationException.class, code);
        assertEquals(ruleId, ex.getRuleId());
    }

    private TreatmentCourse newCourse(String id) {
        Appointment a = new OnlineAppointment("A-" + id, patient, LocalDateTime.of(2026, 12, 21, 9, 0), "W");
        return new TreatmentCourse(id, a);
    }

    /** A PENDING course with a practitioner, one consultation (60) and a duration. */
    private TreatmentCourse readyCourse(String id) {
        TreatmentCourse c = newCourse(id);
        c.setContactPractitioner(gp);
        c.addService(new Consultation("S1", "consult", 60, 30));
        c.setDuration(3);
        return c;
    }

    // BR01 context Person inv: name.size() > 0 and (email <> null or phone <> null)
    @Test
    public void br01_personNeedsNameAndContact() {
        assertBreaks("BR01", () -> new Patient("P2", "No Contact", LocalDate.of(2000, 1, 1), "", "", "a"));
        assertBreaks("BR01", () -> new Patient("P3", " ", LocalDate.of(2000, 1, 1), "123", null, "a"));
        new Patient("P4", "Phone Only", LocalDate.of(2000, 1, 1), "+971500000000", null, "a"); // valid
    }

    // BR02 inv: costs >= 0; pre setDuration: days >= 1
    @Test
    public void br02_noNegativeChargesOrDurations() {
        assertBreaks("BR02", () -> new Medicine("M", "m", null, -1.0, 2));
        assertBreaks("BR02", () -> new RestartFee(-10));
        assertBreaks("BR02", () -> new InsuranceSurcharge(-0.1));
        assertBreaks("BR02", () -> newCourse("C1").setDuration(0));          // boundary below
        TreatmentCourse c = newCourse("C2");
        c.setDuration(1);                                                     // boundary: smallest valid
        assertEquals(1, c.getDurationDays());
    }

    // BR03 multiplicity: TreatmentCourse.services 1..*
    @Test
    public void br03_courseNeedsAtLeastOneServiceForEstimate() {
        TreatmentCourse c = newCourse("C1");
        c.setContactPractitioner(gp);
        assertBreaks("BR03", c::calculateEstimate);
        c.addService(new Consultation("S1", "consult", 60, 30));
        assertEquals(60.0, c.calculateEstimate(), DELTA);
    }

    // BR04 activate: pre status = PENDING and agreedCost > 0 and duration >= 1; post status = ACTIVE
    @Test
    public void br04_activateNeedsAgreementAndPendingStatus() {
        TreatmentCourse c = readyCourse("C1");
        c.calculateEstimate();
        assertBreaks("BR04", c::activate);                                   // not agreed yet
        c.agree();
        c.activate();
        assertEquals(CourseStatus.ACTIVE, c.getStatus());                    // post-condition
        assertBreaks("BR04", c::activate);                                   // already ACTIVE
    }

    // BR05 agree: pre estimatedCost > 0; post agreedCost = estimatedCost
    @Test
    public void br05_agreeNeedsEstimateAndCopiesIt() {
        TreatmentCourse c = readyCourse("C1");
        assertBreaks("BR05", c::agree);                                      // no estimate yet
        c.calculateEstimate();
        c.agree();
        assertEquals(c.getEstimatedCost(), c.getAgreedCost(), DELTA);
    }

    // BR06 navigation: self.patient.history.records ... no service substance = record allergy
    @Test
    public void br06_allergyConflictBlocksAgreement() {
        patient.getHistory().addRecord(new lhm.model.MedicalRecord("R1", LocalDate.of(2024, 1, 1),
                "reaction", "penicillin"));
        TreatmentCourse c = readyCourse("C1");
        Medicine amoxicillin = new Medicine("MED1", "Amoxicillin", "penicillin", 0.5, 21);
        c.addService(amoxicillin);
        c.calculateEstimate();
        assertBreaks("BR06", c::agree);
        c.removeService(amoxicillin);                                         // practitioner revises (3b.1)
        c.calculateEstimate();
        c.agree();
        assertTrue(c.getAgreedCost() > 0);
    }

    // BR07 restart fee: pre isRestart; adjustments->select(RestartFee)->size() <= 1
    @Test
    public void br07_restartFeeOnlyOnceAndOnlyForRestart() {
        TreatmentCourse normal = readyCourse("C1");
        assertBreaks("BR07", () -> normal.addAdjustment(new RestartFee(150)));

        normal.cancel("stopped");
        Appointment a2 = new OnlineAppointment("A2", patient, LocalDateTime.of(2026, 12, 28, 9, 0), "W2");
        TreatmentCourse restart = new TreatmentCourse("C2", a2, normal);
        restart.setContactPractitioner(gp);
        restart.addService(new Consultation("S1", "consult", 60, 30));
        restart.addAdjustment(new RestartFee(150));
        assertEquals(210.0, restart.getEstimatedCost(), DELTA);
        assertBreaks("BR07", () -> restart.addAdjustment(new RestartFee(150)));
    }

    // BR07 a PENDING or ACTIVE course cannot be restarted
    @Test
    public void br07_cannotRestartAnOpenCourse() {
        TreatmentCourse open = readyCourse("C1");
        Appointment a2 = new OnlineAppointment("A2", patient, LocalDateTime.of(2026, 12, 28, 9, 0), "W2");
        assertBreaks("BR07", () -> new TreatmentCourse("C2", a2, open));
    }

    // BR08 InsurancePolicy inv: coverage >= 0; multiplicity insurer 1
    @Test
    public void br08_policyNeedsInsurerAndNonNegativeCoverage() {
        Insurer insurer = new Insurer("I1", "Test Insurer", 0.1);
        assertBreaks("BR08", () -> new InsurancePolicy("X1", -1, LocalDate.now().plusDays(1), insurer));
        assertBreaks("BR08", () -> new InsurancePolicy("X2", 100, LocalDate.now().plusDays(1), null));
    }

    // BR09 specialists: unique and different from the contact practitioner
    @Test
    public void br09_specialistAddedOnlyOnce() {
        Appointment a = system.requestAppointment(Channel.ONLINE,
                "Sam Lee|1990-01-01|+971500000077|sam@example.com|x|2026-12-21T09:00");
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        system.allocatePractitioner(a.getAppointmentId());
        system.selectServices(c.getCourseId(), Collections.singletonList("OP1"), 2);
        system.addSpecialist(c.getCourseId(), SeedData.SURGEON_ID);
        assertBreaks("BR09", () -> system.addSpecialist(c.getCourseId(), SeedData.SURGEON_ID));
        assertBreaks("BR09", () -> system.addSpecialist(c.getCourseId(), "D1")); // not a specialist
    }

    // BR10 pre: arguments must not be null
    @Test
    public void br10_nullArgumentsAreRejected() {
        TreatmentCourse c = newCourse("C1");
        assertBreaks("BR10", () -> c.addService(null));
        assertBreaks("BR10", () -> c.addAdjustment((CostAdjustment) null));
        assertBreaks("BR10", () -> new OnlineAppointment("A9", null, LocalDateTime.now(), "W"));
        assertBreaks("BR10", () -> system.findCourse("does-not-exist"));
    }

    // BR11 complete: pre status = ACTIVE and finalCost >= 0; post COMPLETED with date
    @Test
    public void br11_completeOnlyActiveCourseWithValidCost() {
        TreatmentCourse c = readyCourse("C1");
        assertBreaks("BR11", () -> c.complete(100));                         // still PENDING
        c.calculateEstimate();
        c.agree();
        c.activate();
        assertBreaks("BR11", () -> c.complete(-5));
        c.complete(0);                                                       // boundary: free is allowed
        assertEquals(CourseStatus.COMPLETED, c.getStatus());
    }

    // BR12 cancel: pre status in {PENDING, ACTIVE} and reason given
    @Test
    public void br12_cancelNeedsOpenCourseAndReason() {
        TreatmentCourse c = readyCourse("C1");
        assertBreaks("BR12", () -> c.cancel(" "));
        c.cancel("patient request");
        assertBreaks("BR12", () -> c.cancel("again"));                       // already CANCELLED
    }

    // BR13 multiplicity: Appointment begins 0..1 TreatmentCourse
    @Test
    public void br13_appointmentBeginsAtMostOneCourse() {
        Appointment a = new OnlineAppointment("A1", patient, LocalDateTime.of(2026, 12, 21, 9, 0), "W");
        new TreatmentCourse("C1", a);
        assertBreaks("BR13", () -> new TreatmentCourse("C2", a));
    }

    // BR14 multiplicity: exactly one contact practitioner before estimating
    @Test
    public void br14_estimateNeedsContactPractitioner() {
        TreatmentCourse c = newCourse("C1");
        c.addService(new Consultation("S1", "consult", 60, 30));
        assertBreaks("BR14", c::calculateEstimate);
    }

    // BR15 sendNotification: pre confirmation implies ACTIVE; post one more notification
    @Test
    public void br15_confirmationOnlyForActiveCourse() {
        Appointment a = system.requestAppointment(Channel.ONLINE,
                "Sam Lee|1990-01-01|+971500000077|sam@example.com|x|2026-12-21T09:00");
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        system.allocatePractitioner(a.getAppointmentId());
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1"), 1);
        assertBreaks("BR15", () -> system.sendNotification(c.getCourseId(), "confirmation"));
        system.estimateTreatmentCost(c.getCourseId());
        system.recordAgreement(c.getCourseId(), true);
        system.activateCourse(c.getCourseId());
        system.sendNotification(c.getCourseId(), "confirmation");
        assertEquals(1, c.getNotifications().size());
    }
}