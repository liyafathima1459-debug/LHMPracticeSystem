package lhm.course;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lhm.appointment.OnlineAppointment;
import lhm.model.CourseStatus;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.model.Specialist;
import lhm.model.SpecialistRole;
import lhm.ocl.ConstraintViolationException;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for TreatmentCourse and the Service / CostAdjustment hierarchies.
 * Each test builds its own small course, so tests do not depend on each other.
 */
public class TreatmentCourseTest {

    private static final double DELTA = 0.001;

    private Patient patient;
    private Practitioner gp;
    private TreatmentCourse course;

    @Before
    public void setUp() {
        patient = new Patient("P1", "Test Patient", LocalDate.of(1990, 1, 1), "+971500000099",
                "test.patient@example.com", "1 Test Street");
        gp = new Practitioner("D1", "Test Doctor", LocalDate.of(1980, 1, 1), null, "doc@lhm.co.uk", "GP");
        course = newCourse("C1");
    }

    private TreatmentCourse newCourse(String id) {
        OnlineAppointment a = new OnlineAppointment("A-" + id, patient, LocalDateTime.of(2026, 12, 21, 9, 0), "W1");
        return new TreatmentCourse(id, a);
    }

    // ------------------------------------------------ pricing (polymorphism)

    @Test
    public void eachServiceSubclassWorksOutItsOwnCharge() {
        assertEquals(120.0, new Consultation("S1", "consult", 60, 45).calculateCharge(), DELTA);   // 2 blocks
        assertEquals(60.0, new Consultation("S2", "consult", 60, 30).calculateCharge(), DELTA);    // boundary: exactly 1 block
        assertEquals(35.0, new Vaccination("S3", "flu", "flu-vac", 25, 1, 10).calculateCharge(), DELTA);
        assertEquals(10.5, new Medicine("S4", "tabs", "x", 0.5, 21).calculateCharge(), DELTA);
        assertEquals(2100.0, new Operation("S5", "knee", 1500, 300, 2).calculateCharge(), DELTA);
    }

    @Test
    public void estimateIsSumOfServicesThenAdjustmentsInOrder() {
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 45));   // 120
        course.addService(new Vaccination("S2", "flu", "v", 25, 1, 10)); //  35
        assertEquals(155.0, course.calculateEstimate(), DELTA);

        course.addAdjustment(new InsuranceSurcharge(0.10));            // 155 * 1.10
        assertEquals(170.5, course.getEstimatedCost(), DELTA);
    }

    @Test
    public void specialistFeeIsAddedToEstimate() {
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 30));   // 60
        Specialist surgeon = new Specialist("S-1", "Surgeon", LocalDate.of(1970, 1, 1), null,
                "s@lhm.co.uk", "Ortho", SpecialistRole.SURGEON);
        surgeon.joinCourse(course);
        assertEquals(60.0 + 400.0, course.calculateEstimate(), DELTA);
    }

    // ------------------------------------------------ life cycle

    @Test
    public void fullLifeCyclePendingActiveCompleted() {
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 30));
        course.setDuration(5);
        course.calculateEstimate();
        course.agree();
        course.activate();
        assertEquals(CourseStatus.ACTIVE, course.getStatus());
        assertNotNull(course.getStartDate());

        course.complete(75.0);
        assertEquals(CourseStatus.COMPLETED, course.getStatus());
        assertEquals(75.0, course.getFinalCost(), DELTA);
        assertNotNull(course.getCompletionDate());
    }

    @Test
    public void durationCanChangeWhileCourseIsActive() {
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 30));
        course.setDuration(5);
        course.calculateEstimate();
        course.agree();
        course.activate();
        course.setDuration(10); // case study: duration may change during treatment
        assertEquals(10, course.getDurationDays());
    }

    @Test
    public void cancelRecordsReason() {
        course.cancel("patient moved abroad");
        assertEquals(CourseStatus.CANCELLED, course.getStatus());
        assertEquals("patient moved abroad", course.getCancelReason());
    }

    @Test
    public void servicesCannotBeAddedAfterActivation() {
        course.setContactPractitioner(gp);
        course.addService(new Consultation("S1", "consult", 60, 30));
        course.setDuration(1);
        course.calculateEstimate();
        course.agree();
        course.activate();
        ConstraintViolationException ex = assertThrows(ConstraintViolationException.class,
                () -> course.addService(new Medicine("S2", "m", null, 1, 1)));
        assertEquals("BR04", ex.getRuleId());
    }

    @Test
    public void restartedCourseKeepsLinkToPreviousCourse() {
        course.cancel("first attempt cancelled");
        OnlineAppointment a2 = new OnlineAppointment("A2", patient, LocalDateTime.of(2026, 12, 28, 9, 0), "W2");
        TreatmentCourse restart = new TreatmentCourse("C2", a2, course);
        assertTrue(restart.isRestart());
        assertEquals(course, restart.getRestartOf());
    }
}