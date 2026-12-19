package lhm.app;

import java.util.Arrays;
import java.util.Collections;
import lhm.appointment.Appointment;
import lhm.course.TreatmentCourse;
import lhm.model.Channel;
import lhm.model.MedicalHistory;
import lhm.model.MedicalRecord;
import lhm.model.Practitioner;
import lhm.ocl.ConstraintViolationException;
import lhm.system.LHMPracticeSystem;

/**
 * Console demo of UC-01 Start Treatment Course. Runs four scenarios that walk
 * through the main flow, the alternative flows and the exceptions of the A1
 * use case description. Right-click -> Run File in NetBeans.
 */
public class Main {

    public static void main(String[] args) {
        LHMPracticeSystem system = SeedData.newSystem();
        scenario1OnlineNewPatient(system);
        scenario2WalkInExistingPatient(system);
        scenario3RefuseThenRestart(system);
        scenario4RegistrationFails(system);

        System.out.println("\n=== Site manager: list of treatment courses ===");
        for (TreatmentCourse c : system.listCourses()) {
            System.out.printf("  %s  %-14s %-10s agreed %8.2f  final %8.2f%n", c.getCourseId(),
                    c.getPatient().getName(), c.getStatus(), c.getAgreedCost(), c.getFinalCost());
        }
    }

    /** Main flow, steps 1-8, with alternative 2a (new patient, history skipped). */
    private static void scenario1OnlineNewPatient(LHMPracticeSystem system) {
        title("Scenario 1: new patient books online (main flow + 2a)");
        Appointment a = system.requestAppointment(Channel.ONLINE,
                "Yousef Rahman|1998-07-21|+971500000020|yousef.rahman@example.com|5 Palm Street|2026-12-21T09:00");
        System.out.println("1. Appointment " + a.getAppointmentId() + ": " + a.describeOrigin());
        System.out.println("2. Patient registered as " + a.getPatient().getPatientId());
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        Practitioner p = system.allocatePractitioner(a.getAppointmentId());
        System.out.println("3. Contact practitioner: " + p.getName());
        System.out.println("   History review: " + (system.reviewMedicalHistory(a.getPatient().getPatientId()) == null
                ? "skipped (new patient, 2a)" : "done"));
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1", "VAC1"), 7);
        System.out.println("4. Services: " + c.getServices() + ", duration " + c.getDurationDays() + " days");
        System.out.printf("5. Estimate: %.2f%n", system.estimateTreatmentCost(c.getCourseId()));
        system.recordAgreement(c.getCourseId(), true);
        System.out.printf("6. Patient agreed: %.2f%n", c.getAgreedCost());
        system.activateCourse(c.getCourseId());
        System.out.println("7. Status: " + c.getStatus());
        System.out.println("8. Notification:");
        system.sendNotification(c.getCourseId(), "confirmation");
    }

    /** Walk-in, existing patient: 3a, 3b, 3b.1, 5a, 5b, then completion. */
    private static void scenario2WalkInExistingPatient(LHMPracticeSystem system) {
        title("Scenario 2: existing insured patient walks in (3a, 3b, 3b.1, 5a, 5b)");
        // two other patients take the 10:00 slot of both practitioners, so 3a happens
        Appointment other1 = system.requestAppointment(Channel.ONLINE,
                "Hassan Ali|1987-03-03|+971500000091|hassan.ali@example.com|3 Dune Road|2026-12-21T10:00");
        system.startCourse(other1.getAppointmentId());
        system.allocatePractitioner(other1.getAppointmentId());
        Appointment other2 = system.requestAppointment(Channel.ONLINE,
                "Noura Khalid|1993-09-09|+971500000092|noura.khalid@example.com|8 Lagoon Lane|2026-12-21T10:00");
        system.startCourse(other2.getAppointmentId());
        system.allocatePractitioner(other2.getAppointmentId());

        Appointment a = system.requestAppointment(Channel.WALK_IN,
                "Fatima Noor|1990-04-14|+971500000010|" + SeedData.EXISTING_PATIENT_EMAIL + "|12 Marina Walk|2026-12-21T10:00");
        System.out.println("1. Appointment " + a.getAppointmentId() + ": " + a.describeOrigin());
        System.out.println("2. Existing patient found: " + a.getPatient().getPatientId());
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        Practitioner p = system.allocatePractitioner(a.getAppointmentId());
        System.out.println("3. Contact practitioner: " + p.getName() + " at " + a.getDateTime());

        MedicalHistory h = system.reviewMedicalHistory(a.getPatient().getPatientId());
        System.out.println("3b. Medical history reviewed:");
        for (MedicalRecord r : h.getAllRecords()) {
            System.out.println("    " + r);
        }
        system.selectServices(c.getCourseId(), Arrays.asList("CONS1", "MED1"), 14);
        System.out.println("4. Services chosen: " + c.getServices());
        System.out.println("3b.1 Allergy conflicts: " + system.checkAllergies(c.getCourseId()));
        system.reviseServices(c.getCourseId(), Collections.singletonList("MED1"), Collections.singletonList("MED2"));
        System.out.println("    Revised services: " + c.getServices() + ", conflicts now "
                + system.checkAllergies(c.getCourseId()));

        System.out.printf("5. Estimate: %.2f%n", system.estimateTreatmentCost(c.getCourseId()));
        system.reviseServices(c.getCourseId(), Collections.<String>emptyList(), Collections.singletonList("OP1"));
        system.addSpecialist(c.getCourseId(), SeedData.SURGEON_ID);
        System.out.printf("5b. Complex: operation + surgeon added, estimate %.2f%n", c.getEstimatedCost());
        boolean covered = system.verifyInsuranceCover(c.getCourseId());
        System.out.printf("5a. Insurance cover verified: %s, estimate with surcharge %.2f%n", covered, c.getEstimatedCost());
        system.recordAgreement(c.getCourseId(), true);
        system.activateCourse(c.getCourseId());
        System.out.println("7. Status: " + c.getStatus());
        System.out.println("8. Notifications:");
        system.sendNotification(c.getCourseId(), "confirmation");
        system.sendNotification(c.getCourseId(), "allocation");
        c.complete(2900.00);
        System.out.printf("   Course completed on %s, final cost %.2f%n", c.getCompletionDate(), c.getFinalCost());
    }

    /** 6a: patient refuses and cancels; later the course is re-started (5c), SMS only. */
    private static void scenario3RefuseThenRestart(LHMPracticeSystem system) {
        title("Scenario 3: estimate refused (6a), then course restarted (5c), SMS channel");
        Appointment a = system.requestAppointment(Channel.WALK_IN,
                "Ahmed Saleh|1965-02-11|+971500000030||9 Creek Road|2026-12-22T11:00");
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        system.allocatePractitioner(a.getAppointmentId());
        system.selectServices(c.getCourseId(), Collections.singletonList("CONS1"), 3);
        System.out.printf("5. Estimate %.2f%n", system.estimateTreatmentCost(c.getCourseId()));
        system.recordAgreement(c.getCourseId(), false);
        System.out.println("6a. Patient refused the estimate and cancels:");
        system.cancelCourse(c.getCourseId(), "6a patient refused estimate");
        System.out.println("    Status: " + c.getStatus());

        Appointment again = system.requestAppointment(Channel.WALK_IN,
                "Ahmed Saleh|1965-02-11|+971500000030||9 Creek Road|2026-12-29T11:00");
        TreatmentCourse restart = system.restartCourse(again.getAppointmentId(), c.getCourseId());
        system.allocatePractitioner(again.getAppointmentId());
        system.selectServices(restart.getCourseId(), Collections.singletonList("CONS1"), 3);
        system.applyRestartFee(restart.getCourseId());
        System.out.printf("5c. Restart fee added, estimate %.2f%n", restart.getEstimatedCost());
        system.recordAgreement(restart.getCourseId(), true);
        system.activateCourse(restart.getCourseId());
        System.out.println("8. Notification (patient has no e-mail, so SMS is chosen at run time):");
        system.sendNotification(restart.getCourseId(), "confirmation");
    }

    /** E1 and an OCL guard in action. */
    private static void scenario4RegistrationFails(LHMPracticeSystem system) {
        title("Scenario 4: exceptions (E1 and an OCL pre-condition)");
        try {
            system.requestAppointment(Channel.ONLINE, "No Contact|2000-01-01|||nowhere|2026-12-23T09:00");
        } catch (ConstraintViolationException ex) {
            System.out.println("E1 rejected: " + ex.getMessage());
        }
        Appointment a = system.requestAppointment(Channel.ONLINE,
                "Mona Faris|1992-05-05|+971500000040|mona@example.com|1 Gate Ave|2026-12-23T09:00");
        TreatmentCourse c = system.startCourse(a.getAppointmentId());
        try {
            system.activateCourse(c.getCourseId());
        } catch (ConstraintViolationException ex) {
            System.out.println("Activation blocked: " + ex.getMessage());
        }
    }

    private static void title(String text) {
        System.out.println("\n=== " + text + " ===");
    }
}