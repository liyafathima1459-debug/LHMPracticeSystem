package lhm.model;

import lhm.course.TreatmentCourse;

/**
 * External insurer (A1 secondary actor / class Insurer, «use» TreatmentCourse).
 * In this console version the insurer's web service is simulated:
 * it covers a course whose estimate is within the policy coverage, and
 * charges a fixed percentage surcharge.
 */
public class Insurer {

    private final String insurerId;
    private final String name;
    private final double surchargeRate;

    public Insurer(String insurerId, String name, double surchargeRate) {
        this.insurerId = insurerId;
        this.name = name;
        this.surchargeRate = surchargeRate;
    }

    /** Cover is verified when the patient has a valid policy that covers the estimate. */
    public boolean verifyCover(TreatmentCourse c) {
        InsurancePolicy p = c.getPatient().getValidPolicy();
        return p != null && p.getInsurer() == this && p.getCoverage() >= c.getEstimatedCost();
    }

    /** Surcharge rate (e.g. 0.10 = 10 %) applied to the course estimate. */
    public double getSurcharge(TreatmentCourse c) {
        return surchargeRate;
    }

    public String getInsurerId() { return insurerId; }
    public String getName() { return name; }
}
