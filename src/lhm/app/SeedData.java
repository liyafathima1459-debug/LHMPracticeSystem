package lhm.app;

import java.time.LocalDate;
import lhm.course.Consultation;
import lhm.course.Medicine;
import lhm.course.Operation;
import lhm.course.Vaccination;
import lhm.model.InsurancePolicy;
import lhm.model.Insurer;
import lhm.model.MedicalRecord;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.model.Receptionist;
import lhm.model.Specialist;
import lhm.model.SpecialistRole;
import lhm.system.LHMPracticeSystem;

/**
 * Seed (test) data shared by the demo and the JUnit tests. All names,
 * e-mails and phone numbers are made up. The values are small and easy to
 * check by hand, and they cover the normal, alternative and error paths.
 *
 * Service prices (worked out by each subclass):
 *   CONS1  GP consultation, 45 min at 60 per 30 min      -> 2 blocks  = 120.00
 *   VAC1   Influenza vaccine, 1 dose x 25 + fee 10         ->            35.00
 *   MED1   Amoxicillin (penicillin), 21 x 0.50             ->            10.50
 *   MED2   Clarithromycin, 14 x 0.80                        ->            11.20
 *   OP1    Knee arthroscopy, 1500 + 2 h x 300              ->          2100.00
 */
public final class SeedData {

    public static final String EXISTING_PATIENT_EMAIL = "fatima.noor@example.com";
    public static final String SURGEON_ID = "S-SUR1";
    public static final String CONSULTANT_ID = "S-CON1";

    private SeedData() {
    }

    public static LHMPracticeSystem load(LHMPracticeSystem system) {
        // staff
        system.addStaff(new Receptionist("R1", "Lina Haddad", LocalDate.of(1995, 3, 2), 
                "+971500000001", "lina@lhm.co.uk"));
        system.addStaff(new Practitioner("D1", "Amira Khan", LocalDate.of(1980, 6, 10), 
                "+971500000002", "amira.khan@lhm.co.uk", "General Practice"));
        system.addStaff(new Practitioner("D2", "Omar Siddiqui", LocalDate.of(1978, 1, 22),
                "+971500000003", "omar.siddiqui@lhm.co.uk", "Internal Medicine"));
        system.addStaff(new Specialist(SURGEON_ID, "James Patel", LocalDate.of(1975, 9, 5),
                "+971500000004", "james.patel@lhm.co.uk", "Orthopaedics", SpecialistRole.SURGEON));
        system.addStaff(new Specialist(CONSULTANT_ID, "Sara Ali", LocalDate.of(1983, 11, 30), 
                "+971500000005", "sara.ali@lhm.co.uk", "Anaesthetics", SpecialistRole.CONSULTANT));

        // service catalogue
        system.addService(new Consultation("CONS1", "GP consultation", 60.0, 45));
        system.addService(new Vaccination("VAC1", "Influenza vaccination", "influenza-vaccine", 25.0, 1, 10.0));
        system.addService(new Medicine("MED1", "Amoxicillin 500mg", "penicillin", 0.50, 21));
        system.addService(new Medicine("MED2", "Clarithromycin 250mg", "clarithromycin", 0.80, 14));
        system.addService(new Operation("OP1", "Knee arthroscopy", 1500.0, 300.0, 2));

        // existing patient with history (penicillin allergy) and a valid policy
        Insurer insurer = new Insurer("I1", "Thames Health Insurance", 0.10);
        Patient fatima = new Patient("P-EX1", "Fatima Noor", LocalDate.of(1990, 4, 14),
                "+971500000010", EXISTING_PATIENT_EMAIL, "12 Marina Walk");
        fatima.getHistory().addRecord(new MedicalRecord("MR1", LocalDate.of(2023, 2, 1),
                "Rash after antibiotics", "penicillin"));
        fatima.getHistory().addRecord(new MedicalRecord("MR2", LocalDate.of(2025, 8, 19),
                "Knee pain, physiotherapy", null));
        fatima.addInsurancePolicy(new InsurancePolicy("THI-0001", 5000.0,
                LocalDate.now().plusYears(1), insurer));
        system.addPatient(fatima);
        return system;
    }

    public static LHMPracticeSystem newSystem() {
        return load(new LHMPracticeSystem());
    }
}