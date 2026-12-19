package lhm.app;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import lhm.appointment.Appointment;
import lhm.appointment.OnlineAppointment;
import lhm.course.Consultation;
import lhm.course.Medicine;
import lhm.course.RestartFee;
import lhm.course.TreatmentCourse;
import lhm.model.InsurancePolicy;
import lhm.model.Insurer;
import lhm.model.MedicalRecord;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.ocl.ConstraintViolationException;
import lhm.system.LHMPracticeSystem;

/**
 * Shows each group of OCL constraints at work: for every rule it runs one
 * call that breaks the rule (and prints the rejection) and, where useful,
 * one call that keeps it. Right-click -> Run File in NetBeans.
 */
public class OclDemo {

    private static final Patient PATIENT = new Patient("P1", "Rana Aziz", LocalDate.of(1991, 1, 1),
            "+971500000055", "rana@example.com", "1 Test Street");
    private static final Practitioner GP = new Practitioner("D9", "Amira Khan", LocalDate.of(1980, 1, 1),
            null, "amira@lhm.co.uk", "GP");
    private static int next = 1;

    public static void main(String[] args) {
        System.out.println("=== A. Multiplicity constraints ===");
        TreatmentCourse empty = course();
        empty.setContactPractitioner(GP);
        attempt("BR03 estimate with 0 services", empty::calculateEstimate);
        TreatmentCourse noGp = course();
        noGp.addService(new Consultation("S1", "GP consultation", 60, 30));
        attempt("BR14 estimate with no contact practitioner", noGp::calculateEstimate);
        Appointment a = appointment();
        new TreatmentCourse("C-A", a);
        attempt("BR13 second course on the same appointment", () -> new TreatmentCourse("C-B", a));
        attempt("BR08 policy without an insurer", () -> new InsurancePolicy("X1", 100, LocalDate.now(), null));

        System.out.println("\n=== B. Navigation constraint ===");
        PATIENT.getHistory().addRecord(new MedicalRecord("R1", LocalDate.of(2023, 2, 1), "Rash", "penicillin"));
        TreatmentCourse allergic = ready();
        Medicine amoxicillin = new Medicine("MED1", "Amoxicillin 500mg", "penicillin", 0.5, 21);
        allergic.addService(amoxicillin);
        allergic.calculateEstimate();
        attempt("BR06 agree with a penicillin medicine for a penicillin-allergic patient", allergic::agree);
        allergic.removeService(amoxicillin);
        allergic.calculateEstimate();
        allergic.agree();
        System.out.printf("  OK      after removing it, agreed cost = %.2f%n", allergic.getAgreedCost());

        System.out.println("\n=== C. Pre-conditions ===");
        TreatmentCourse c = ready();
        attempt("BR05 agree before any estimate", c::agree);
        c.calculateEstimate();
        attempt("BR04 activate before the patient agrees", c::activate);
        attempt("BR07 restart fee on a course that is not a restart", () -> c.addAdjustment(new RestartFee(150)));
        attempt("BR12 cancel without a reason", () -> c.cancel(" "));
        attempt("BR10 add a null service", () -> c.addService(null));
        LHMPracticeSystem system = SeedData.newSystem();
        Appointment sa = system.requestAppointment(lhm.model.Channel.ONLINE,
                "Sam Lee|1990-01-01|+971500000077|sam@example.com|x|2026-12-21T09:00");
        TreatmentCourse sc = system.startCourse(sa.getAppointmentId());
        system.allocatePractitioner(sa.getAppointmentId());
        system.selectServices(sc.getCourseId(), Collections.singletonList("CONS1"), 1);
        attempt("BR15 send a confirmation for a PENDING course",
                () -> system.sendNotification(sc.getCourseId(), "confirmation"));

        System.out.println("\n=== D. Post-conditions ===");
        c.agree();
        System.out.printf("  OK      BR05 post: agreedCost (%.2f) = estimatedCost (%.2f)%n",
                c.getAgreedCost(), c.getEstimatedCost());
        c.activate();
        System.out.println("  OK      BR04 post: status = " + c.getStatus() + ", startDate = " + c.getStartDate());
        c.complete(60.0);
        System.out.println("  OK      BR11 post: status = " + c.getStatus() + ", completionDate = "
                + c.getCompletionDate());
        attempt("BR11 complete a course that is already COMPLETED", () -> c.complete(60.0));

        System.out.println("\n=== E. Invariants ===");
        attempt("BR01 patient with no e-mail and no phone",
                () -> new Patient("P2", "No Contact", LocalDate.of(2000, 1, 1), "", "", "x"));
        attempt("BR02 medicine with a negative unit price", () -> new Medicine("M", "m", null, -1.0, 2));
        attempt("BR02 duration of 0 days", () -> course().setDuration(0));
        attempt("BR08 policy with negative coverage",
                () -> new InsurancePolicy("X2", -1, LocalDate.now(), new Insurer("I", "Insurer", 0.1)));
    }

    private static void attempt(String what, Runnable action) {
        try {
            action.run();
            System.out.println("  ACCEPTED " + what);
        } catch (ConstraintViolationException ex) {
            System.out.println("  REJECTED " + what);
            System.out.println("           -> " + ex.getMessage());
        }
    }

    private static Appointment appointment() {
        return new OnlineAppointment("A" + next, PATIENT, LocalDateTime.of(2026, 12, 21, 9, 0), "W" + next++);
    }

    private static TreatmentCourse course() {
        return new TreatmentCourse("C" + next, appointment());
    }

    private static TreatmentCourse ready() {
        TreatmentCourse c = course();
        c.setContactPractitioner(GP);
        c.addService(new Consultation("S1", "GP consultation", 60, 30));
        c.setDuration(3);
        return c;
    }
}