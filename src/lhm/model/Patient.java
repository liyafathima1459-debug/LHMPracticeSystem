package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A client of LHM (A1: Patient).
 * Composition: a patient owns exactly one MedicalHistory (1 -- 1).
 * Association: a patient holds 0..* InsurancePolicy.
 */
public class Patient extends Person {

    private final String patientId;
    private String address;
    private final MedicalHistory history;
    private final List<InsurancePolicy> policies = new ArrayList<InsurancePolicy>();

    public Patient(String patientId, String name, LocalDate dob, String phone, String email,
                   String address) {
        super(name, dob, phone, email);
        this.patientId = patientId;
        this.address = address;
        this.history = new MedicalHistory("H-" + patientId); // created with, and owned by, the patient
    }

    public MedicalHistory getHistory() {
        return history;
    }

    public void addInsurancePolicy(InsurancePolicy p) {
        lhm.ocl.Ocl.pre("BR10", p != null, "policy must not be null");
        policies.add(p);
    }

    /** Returns the first valid policy, or null if the patient is not insured. */
    public InsurancePolicy getValidPolicy() {
        for (InsurancePolicy p : policies) {
            if (p.validate()) {
                return p;
            }
        }
        return null;
    }

    /** "Existing patient" in UC-01 = has at least one medical record. */
    public boolean isExisting() {
        return !history.getAllRecords().isEmpty();
    }

    public List<InsurancePolicy> getPolicies() {
        return Collections.unmodifiableList(policies);
    }

    public String getPatientId() { return patientId; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
