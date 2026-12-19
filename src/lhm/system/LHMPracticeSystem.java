package lhm.system;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lhm.appointment.Appointment;
import lhm.appointment.OnlineAppointment;
import lhm.appointment.WalkInAppointment;
import lhm.course.InsuranceSurcharge;
import lhm.course.RestartFee;
import lhm.course.Service;
import lhm.course.TreatmentCourse;
import lhm.model.Channel;
import lhm.model.CourseStatus;
import lhm.model.InsurancePolicy;
import lhm.model.Insurer;
import lhm.model.MedicalHistory;
import lhm.model.Patient;
import lhm.model.Person;
import lhm.model.Practitioner;
import lhm.model.Receptionist;
import lhm.model.Specialist;
import lhm.model.Staff;
import lhm.notification.EmailGateway;
import lhm.notification.Notification;
import lhm.notification.NotificationGateway;
import lhm.notification.PatientNotification;
import lhm.notification.PractitionerNotification;
import lhm.notification.SmsGateway;
import lhm.ocl.ConstraintViolationException;
import lhm.ocl.Ocl;

/**
 * «system» facade for UC-01 Start Treatment Course (A1: LHMPracticeSystem).
 * Actors talk only to this class; it co-ordinates the entity objects in the
 * order shown in the A1 sequence diagram. Data is kept in memory (no GUI and
 * no database are required by the brief).
 */
public class LHMPracticeSystem {

    /** Fee added when an existing treatment is re-started (business rule). */
    public static final double RESTART_FEE = 150.0;
    /** How many hourly slots allocatePractitioner looks ahead (alternative flow 3a). */
    public static final int SLOT_SEARCH_HOURS = 8;

    private final Map<String, Patient> patientsByEmail = new LinkedHashMap<String, Patient>();
    private final Map<String, Staff> staffById = new LinkedHashMap<String, Staff>();
    private final List<Practitioner> practitioners = new ArrayList<Practitioner>();
    private final Map<String, Service> serviceCatalogue = new LinkedHashMap<String, Service>();
    private final Map<String, Appointment> appointments = new LinkedHashMap<String, Appointment>();
    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<String, TreatmentCourse>();
    private final List<String> failureLog = new ArrayList<String>();

    private final NotificationGateway emailGateway;
    private final NotificationGateway smsGateway;
    private Receptionist onDutyReceptionist;

    private int nextPatient = 1;
    private int nextAppointment = 1;
    private int nextCourse = 1;

    public LHMPracticeSystem(NotificationGateway emailGateway, NotificationGateway smsGateway) {
        this.emailGateway = emailGateway;
        this.smsGateway = smsGateway;
    }

    public LHMPracticeSystem() {
        this(new EmailGateway("smtp.lhm.co.uk"), new SmsGateway("LHM-SMS"));
    }

    // ================================================================ set-up (seed data)

    public void addStaff(Staff s) {
        staffById.put(s.getStaffId(), s);
        if (s instanceof Practitioner && !(s instanceof Specialist)) {
            practitioners.add((Practitioner) s);
        }
        if (s instanceof Receptionist && onDutyReceptionist == null) {
            onDutyReceptionist = (Receptionist) s;
        }
    }

    public void addService(Service s) {
        serviceCatalogue.put(s.getServiceId(), s);
    }

    public void addPatient(Patient p) {
        patientsByEmail.put(key(p), p);
    }

    // ================================================================ step 1-2

    /**
     * Step 1: a patient asks for an appointment, online or at the desk.
     * details = "name|dob(yyyy-mm-dd)|phone|email|address|slot(yyyy-mm-ddThh:mm)"
     * Step 2 (identify or register) runs inside, because an appointment needs its patient.
     */
    public Appointment requestAppointment(Channel channel, String details) {
        Ocl.pre("BR10", channel != null && details != null, "channel and details are required");
        Patient patient = identifyOrRegisterPatient(details);
        LocalDateTime slot = LocalDateTime.parse(field(details, 5));
        String id = "A" + (nextAppointment++);
        Appointment a;
        if (channel == Channel.WALK_IN) {
            Ocl.pre("BR10", onDutyReceptionist != null, "a receptionist must be on duty for walk-ins");
            a = onDutyReceptionist.registerWalkIn(id, patient, slot);
        } else {
            a = new OnlineAppointment(id, patient, slot, "WEB-" + id);
        }
        appointments.put(id, a);
        return a;
    }

    /** Step 2 / alternative 2a / exception E1. Existing patients are found by e-mail (or phone). */
    public Patient identifyOrRegisterPatient(String details) {
        try {
            String name = field(details, 0);
            LocalDate dob = LocalDate.parse(field(details, 1));
            String phone = field(details, 2);
            String email = field(details, 3);
            String address = field(details, 4);
            String k = (email != null && !email.isEmpty()) ? email.toLowerCase() : phone;
            Patient existing = patientsByEmail.get(k);
            if (existing != null) {
                return existing;                                        // existing patient
            }
            Patient p = new Patient("P" + (nextPatient++), name, dob, phone, email, address); // 2a
            patientsByEmail.put(key(p), p);
            return p;
        } catch (RuntimeException ex) {                                 // E1
            logFailure("E1 patient cannot be registered: " + ex.getMessage());
            throw ex;
        }
    }

    // ================================================================ step 3

    /** Creates the PENDING course record that the later steps fill in. */
    public TreatmentCourse startCourse(String appointmentId) {
        Appointment a = findAppointment(appointmentId);
        TreatmentCourse c = new TreatmentCourse("C" + (nextCourse++), a);
        courses.put(c.getCourseId(), c);
        return c;
    }

    /** Re-starts an earlier CANCELLED or COMPLETED course for the same patient (feeds 5c). */
    public TreatmentCourse restartCourse(String appointmentId, String previousCourseId) {
        Appointment a = findAppointment(appointmentId);
        TreatmentCourse previous = findCourse(previousCourseId);
        Ocl.pre("BR07", previous.getPatient() == a.getPatient(), "only the same patient's course can be restarted");
        TreatmentCourse c = new TreatmentCourse("C" + (nextCourse++), a, previous);
        courses.put(c.getCourseId(), c);
        return c;
    }

    /**
     * Step 3 and alternative 3a: tries the requested slot, then each following
     * hour, until a practitioner is free. Returns null when no slot is found.
     */
    public Practitioner allocatePractitioner(String appointmentId) {
        Appointment a = findAppointment(appointmentId);
        TreatmentCourse c = a.getCourse();
        Ocl.pre("BR13", c != null, "start the course before allocating a practitioner");
        LocalDateTime slot = a.getDateTime();
        for (int h = 0; h < SLOT_SEARCH_HOURS; h++) {
            LocalDateTime candidate = slot.plusHours(h);
            for (Practitioner p : practitioners) {
                if (p.isAvailable(candidate)) {
                    if (h > 0) {
                        a.modify(candidate);                            // 3a: next free slot offered
                        System.out.println("  [3a] requested slot taken, next free slot offered: " + candidate);
                    }
                    p.book(candidate);
                    c.setContactPractitioner(p);
                    return p;
                }
            }
        }
        return null;
    }

    /** Alternative 3a.1: patient declines every slot, so no course is created. */
    public void declineOfferedSlots(String courseId) {
        cancelCourse(courseId, "3a.1 patient declined all offered slots");
    }

    /** Extension 3b: review history of an existing patient. Returns null for a new patient (2a). */
    public MedicalHistory reviewMedicalHistory(String patientId) {
        Patient p = findPatientById(patientId);
        if (!p.isExisting()) {
            return null;                                                // 2a: history check skipped
        }
        return p.getHistory();
    }

    // ================================================================ step 4

    /** Step 4: practitioner chooses services from the catalogue and sets the duration. */
    public void selectServices(String courseId, List<String> serviceIds, int days) {
        TreatmentCourse c = findCourse(courseId);
        Ocl.pre("BR03", serviceIds != null && !serviceIds.isEmpty(), "at least one service must be chosen");
        for (String id : serviceIds) {
            c.addService(findService(id));
        }
        c.setDuration(days);
    }

    /** 3b.1: allergy conflicts between the chosen services and the patient's history. */
    public List<String> checkAllergies(String courseId) {
        TreatmentCourse c = findCourse(courseId);
        return c.getPatient().getHistory().findAllergyConflicts(c.getServices());
    }

    /** 3b.1 / 6a: practitioner swaps services, then returns to step 4. */
    public void reviseServices(String courseId, List<String> removeIds, List<String> addIds) {
        TreatmentCourse c = findCourse(courseId);
        for (String id : removeIds) {
            c.removeService(findService(id));
        }
        for (String id : addIds) {
            c.addService(findService(id));
        }
    }

    // ================================================================ step 5 and its extensions

    public double estimateTreatmentCost(String courseId) {
        return findCourse(courseId).calculateEstimate();
    }

    /** Extension 5b: complex treatment, add a surgeon or consultant. */
    public void addSpecialist(String courseId, String staffId) {
        TreatmentCourse c = findCourse(courseId);
        Staff s = staffById.get(staffId);
        Ocl.pre("BR09", s instanceof Specialist, "staff " + staffId + " is not a specialist");
        ((Specialist) s).joinCourse(c);
        c.calculateEstimate();
    }

    /**
     * Extension 5a: insurer verifies cover. If verified the insurer's surcharge
     * is added; if refused the patient pays directly and nothing is added.
     */
    public boolean verifyInsuranceCover(String courseId) {
        TreatmentCourse c = findCourse(courseId);
        InsurancePolicy policy = c.getPatient().getValidPolicy();
        if (policy == null) {
            return false;
        }
        Insurer insurer = policy.getInsurer();
        boolean covered = insurer.verifyCover(c);
        if (covered) {
            c.addAdjustment(new InsuranceSurcharge(insurer.getSurcharge(c)));
        }
        return covered;
    }

    /** Extension 5c: restart fee for a course that re-starts an earlier one. */
    public void applyRestartFee(String courseId) {
        findCourse(courseId).addAdjustment(new RestartFee(RESTART_FEE));
    }

    // ================================================================ steps 6-8

    /** Step 6 / 6a: records whether the patient accepted the estimate. */
    public void recordAgreement(String courseId, boolean accepted) {
        TreatmentCourse c = findCourse(courseId);
        if (accepted) {
            c.agree();
        }
        // not accepted: the practitioner revises (reviseServices) or the patient cancels (cancelCourse)
    }

    /** Step 7. */
    public TreatmentCourse activateCourse(String courseId) {
        TreatmentCourse c = findCourse(courseId);
        c.activate();
        return c;
    }

    /**
     * Step 8 (Bridge client). event "confirmation" notifies the patient,
     * "allocation" notifies the contact practitioner. The channel is chosen at
     * run time from the recipient's contact details.
     *
     * OCL BR15: pre:  event = 'confirmation' implies course.status = ACTIVE
     *           post: course.notifications->size() = course.notifications@pre->size() + 1
     */
    public Notification sendNotification(String courseId, String event) {
        TreatmentCourse c = findCourse(courseId);
        int before = c.getNotifications().size();
        Notification n;
        if ("confirmation".equals(event)) {
            Ocl.pre("BR15", c.getStatus() == CourseStatus.ACTIVE, "confirmation is sent only for an ACTIVE course");
            Patient p = c.getPatient();
            n = new PatientNotification(p, chooseGateway(p), c.getAppointment().getDateTime());
        } else if ("allocation".equals(event)) {
            Practitioner pr = c.getContactPractitioner();
            Ocl.pre("BR14", pr != null, "no contact practitioner allocated");
            n = new PractitionerNotification(pr, chooseGateway(pr), false);
        } else {
            throw new ConstraintViolationException("BR15", "unknown notification event: " + event);
        }
        n.send(c);
        Ocl.post("BR15", c.getNotifications().size() == before + 1, "notification not recorded");
        return n;
    }

    /** 3a.1, 6a.2 or E2: cancels the course and logs the reason. */
    public void cancelCourse(String courseId, String reason) {
        TreatmentCourse c = findCourse(courseId);
        c.cancel(reason);
        logFailure("course " + courseId + " cancelled: " + reason);
    }

    /** Case study: the site manager may ask for the full list of courses at any time. */
    public Collection<TreatmentCourse> listCourses() {
        return Collections.unmodifiableCollection(courses.values());
    }

    // ================================================================ helpers

    private NotificationGateway chooseGateway(Person p) {
        return p.getEmail() != null ? emailGateway : smsGateway;
    }

    private void logFailure(String reason) {
        failureLog.add(LocalDateTime.now() + " " + reason);
        System.out.println("  [LOG] " + reason);
    }

    public List<String> getFailureLog() {
        return Collections.unmodifiableList(failureLog);
    }

    public Appointment findAppointment(String id) {
        Appointment a = appointments.get(id);
        Ocl.pre("BR10", a != null, "unknown appointment " + id);
        return a;
    }

    public TreatmentCourse findCourse(String id) {
        TreatmentCourse c = courses.get(id);
        Ocl.pre("BR10", c != null, "unknown course " + id);
        return c;
    }

    private Service findService(String id) {
        Service s = serviceCatalogue.get(id);
        Ocl.pre("BR10", s != null, "unknown service " + id);
        return s;
    }

    public Patient findPatientById(String patientId) {
        for (Patient p : patientsByEmail.values()) {
            if (p.getPatientId().equals(patientId)) {
                return p;
            }
        }
        throw new ConstraintViolationException("BR10", "unknown patient " + patientId);
    }

    private static String key(Patient p) {
        return p.getEmail() != null ? p.getEmail().toLowerCase() : p.getPhone();
    }

    private static String field(String details, int index) {
        String[] parts = details.split("\\|", -1);
        Ocl.pre("BR10", parts.length == 6, "details must have 6 fields separated by |");
        return parts[index].trim();
    }

    public NotificationGateway getEmailGateway() { return emailGateway; }
    public NotificationGateway getSmsGateway() { return smsGateway; }
}