package lhm.course;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.appointment.Appointment;
import lhm.model.CourseStatus;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.model.Specialist;
import lhm.notification.Notification;
import lhm.ocl.Ocl;

/**
 * The central entity of UC-01 (A1: TreatmentCourse).
 *
 * Relationships from the A1 class diagram:
 *   Appointment "begins"        1    -- 0..1 TreatmentCourse
 *   Practitioner "contact"      1    -- 0..* TreatmentCourse
 *   TreatmentCourse "contains"  1  <*>-- 1..* Service          (composition)
 *   TreatmentCourse "has"       1  <*>-- 0..* CostAdjustment   (composition)
 *   Specialist "involves"       0..* -- 0..* TreatmentCourse
 *   TreatmentCourse "sends"     1    -- 0..* Notification
 *
 * All state changes go through operations that check the OCL rules
 * (encapsulation: no public setters for status or the cost fields).
 */
public class TreatmentCourse {

    private final String courseId;
    private CourseStatus status = CourseStatus.PENDING;
    private LocalDate startDate;
    private LocalDate completionDate;
    private int durationDays;
    private double estimatedCost;
    private double agreedCost;
    private double finalCost;
    private String cancelReason;

    private final Appointment appointment;
    private final TreatmentCourse restartOf; // previous course when this is a restart, else null
    private Practitioner contactPractitioner;
    private final List<Service> services = new ArrayList<Service>();
    private final List<CostAdjustment> adjustments = new ArrayList<CostAdjustment>();
    private final List<Specialist> specialists = new ArrayList<Specialist>();
    private final List<Notification> notifications = new ArrayList<Notification>();

    public TreatmentCourse(String courseId, Appointment appointment) {
        this(courseId, appointment, null);
    }

    /** Creates a course; when restartOf is given, this course re-starts that one. */
    public TreatmentCourse(String courseId, Appointment appointment, TreatmentCourse restartOf) {
        Ocl.pre("BR10", courseId != null && appointment != null, "course id and appointment are required");
        if (restartOf != null) {
            // OCL BR07: a restart re-opens a course that has ended
            Ocl.pre("BR07", restartOf.getStatus() == CourseStatus.CANCELLED
                    || restartOf.getStatus() == CourseStatus.COMPLETED,
                    "only a CANCELLED or COMPLETED course can be restarted");
        }
        this.courseId = courseId;
        this.appointment = appointment;
        this.restartOf = restartOf;
        appointment.setCourse(this); // BR13: appointment begins at most one course
    }

    // ---------------------------------------------------------------- steps 3-4

    /** OCL BR14: context TreatmentCourse inv: self.contactPractitioner->size() = 1 (once allocated). */
    public void setContactPractitioner(Practitioner p) {
        Ocl.pre("BR10", p != null, "contact practitioner must not be null");
        requireStatus(CourseStatus.PENDING, "BR04");
        this.contactPractitioner = p;
    }

    public void addService(Service s) {
        Ocl.pre("BR10", s != null, "service must not be null");
        requireStatus(CourseStatus.PENDING, "BR04");
        services.add(s);
    }

    public void removeService(Service s) {
        requireStatus(CourseStatus.PENDING, "BR04");
        services.remove(s);
    }

    /**
     * Duration may be set at any time while the course is open (case study).
     * OCL BR02: pre: days >= 1   post: self.durationDays = days
     */
    public void setDuration(int days) {
        Ocl.pre("BR02", days >= 1, "duration must be at least 1 day");
        Ocl.pre("BR12", status == CourseStatus.PENDING || status == CourseStatus.ACTIVE,
                "duration can only change on an open course");
        this.durationDays = days;
        Ocl.post("BR02", this.durationDays == days, "duration not stored");
    }

    // ---------------------------------------------------------------- step 5

    /**
     * Works out the estimate polymorphically: every Service prices itself,
     * every specialist adds their role fee, then every CostAdjustment is applied in order.
     *
     * OCL BR03/BR14 (pre):  self.services->notEmpty() and self.contactPractitioner <> null
     * OCL BR02 (post):      result >= 0 and self.estimatedCost = result
     */
    public double calculateEstimate() {
        Ocl.multiplicity("BR03", services.size(), 1, -1, "TreatmentCourse.services");
        Ocl.multiplicity("BR14", contactPractitioner == null ? 0 : 1, 1, 1,  "TreatmentCourse.contactPractitioner");

        double total = 0;
        for (Service s : services) {
            total += s.calculateCharge();          // dynamic dispatch to the subclass
        }
        for (Specialist sp : specialists) {
            total += sp.getRole().getFee();
        }
        for (CostAdjustment a : adjustments) {
            total = a.apply(total);                // dynamic dispatch to the subclass
        }
        estimatedCost = round2(total);

        Ocl.post("BR02", estimatedCost >= 0, "estimate must not be negative");
        return estimatedCost;
    }

    /** Adds a fee or surcharge, then re-calculates. BR07 limits restart fees to one per course. */
    public void addAdjustment(CostAdjustment a) {
        Ocl.pre("BR10", a != null, "adjustment must not be null");
        requireStatus(CourseStatus.PENDING, "BR04");
        if (a instanceof RestartFee) {
            Ocl.pre("BR07", isRestart(), "a restart fee needs a course that restarts a previous one");
            Ocl.pre("BR07", countRestartFees() == 0, "only one restart fee per course");
        }
        int before = adjustments.size();
        adjustments.add(a);
        calculateEstimate();
        Ocl.post("BR07", adjustments.size() == before + 1, "adjustment not recorded");
    }

    /** Adds a surgeon/consultant (alternative flow 5b). BR09 rules are checked here. */
    public void addSpecialist(Specialist s) {
        Ocl.pre("BR10", s != null, "specialist must not be null");
        requireStatus(CourseStatus.PENDING, "BR04");
        Ocl.pre("BR09", !specialists.contains(s), "specialist already involved in this course");
        Ocl.pre("BR09", s != contactPractitioner, "the contact practitioner cannot also be an added specialist");
        specialists.add(s);
    }

    // ---------------------------------------------------------------- steps 6-7

    /**
     * Patient accepts the estimate (step 6).
     * OCL BR05: pre:  self.status = PENDING and self.estimatedCost > 0
     *                 and allergy check passed (BR06)
     *           post: self.agreedCost = self.estimatedCost
     */
    public void agree() {
        requireStatus(CourseStatus.PENDING, "BR05");
        Ocl.pre("BR05", estimatedCost > 0, "an estimate must be calculated before it can be agreed");
        List<String> conflicts = getPatient().getHistory().findAllergyConflicts(services);
        Ocl.pre("BR06", conflicts.isEmpty(), "allergy conflicts must be resolved first: " + conflicts);
        agreedCost = estimatedCost;
        Ocl.post("BR05", agreedCost == estimatedCost, "agreed cost must equal the estimate");
    }

    /**
     * Marks the course Active (step 7).
     * OCL BR04: pre:  self.status = PENDING and self.agreedCost > 0 and self.durationDays >= 1
     *           post: self.status = ACTIVE and self.startDate <> null
     */
    public void activate() {
        requireStatus(CourseStatus.PENDING, "BR04");
        Ocl.pre("BR04", agreedCost > 0, "the patient must agree the estimate before activation");
        Ocl.pre("BR04", durationDays >= 1, "a duration must be set before activation");
        status = CourseStatus.ACTIVE;
        startDate = LocalDate.now();
        appointment.confirm();
        Ocl.post("BR04", status == CourseStatus.ACTIVE && startDate != null, "course not active");
    }

    /**
     * OCL BR12: pre:  self.status = PENDING or self.status = ACTIVE, reason not empty
     *           post: self.status = CANCELLED
     */
    public void cancel(String reason) {
        Ocl.pre("BR12", status == CourseStatus.PENDING || status == CourseStatus.ACTIVE,
                "only an open course can be cancelled (status is " + status + ")");
        Ocl.pre("BR12", reason != null && !reason.trim().isEmpty(), "a reason must be given");
        status = CourseStatus.CANCELLED;
        cancelReason = reason;
        appointment.cancel();
        Ocl.post("BR12", status == CourseStatus.CANCELLED, "course not cancelled");
    }

    /**
     * End of treatment: the final cost and completion date are recorded (case study).
     * OCL BR11: pre:  self.status = ACTIVE and finalCost >= 0
     *           post: self.status = COMPLETED and self.completionDate <> null
     */
    public void complete(double finalCost) {
        requireStatus(CourseStatus.ACTIVE, "BR11");
        Ocl.pre("BR11", finalCost >= 0, "final cost must not be negative");
        this.finalCost = round2(finalCost);
        status = CourseStatus.COMPLETED;
        completionDate = LocalDate.now();
        Ocl.post("BR11", status == CourseStatus.COMPLETED && completionDate != null, "course not completed");
    }

    public void recordNotification(Notification n) {
        notifications.add(n);
    }

    // ---------------------------------------------------------------- helpers

    private void requireStatus(CourseStatus expected, String ruleId) {
        Ocl.pre(ruleId, status == expected, "course must be " + expected + " (status is " + status + ")");
    }

    private int countRestartFees() {
        int n = 0;
        for (CostAdjustment a : adjustments) {
            if (a instanceof RestartFee) {
                n++;
            }
        }
        return n;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public boolean isRestart() { return restartOf != null; }
    public String getCourseId() { return courseId; }
    public CourseStatus getStatus() { return status; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getCompletionDate() { return completionDate; }
    public int getDurationDays() { return durationDays; }
    public double getEstimatedCost() { return estimatedCost; }
    public double getAgreedCost() { return agreedCost; }
    public double getFinalCost() { return finalCost; }
    public String getCancelReason() { return cancelReason; }
    public Appointment getAppointment() { return appointment; }
    public Patient getPatient() { return appointment.getPatient(); }
    public Practitioner getContactPractitioner() { return contactPractitioner; }
    public TreatmentCourse getRestartOf() { return restartOf; }
    public List<Service> getServices() { return Collections.unmodifiableList(services); }
    public List<CostAdjustment> getAdjustments() { return Collections.unmodifiableList(adjustments); }
    public List<Specialist> getSpecialists() { return Collections.unmodifiableList(specialists); }
    public List<Notification> getNotifications() { return Collections.unmodifiableList(notifications); }
}