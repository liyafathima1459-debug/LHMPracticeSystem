package lhm.model;

import java.time.LocalDate;

/**
 * A patient's insurance policy (A1: InsurancePolicy, "issued by" 0..* -- 1 Insurer).
 *
 * OCL BR08 (invariant + multiplicity):
 *   context InsurancePolicy inv: self.coverage >= 0 and self.insurer->size() = 1
 */
public class InsurancePolicy {

    private final String policyNo;
    private final double coverage;
    private final LocalDate expiryDate;
    private final Insurer insurer;

    public InsurancePolicy(String policyNo, double coverage, LocalDate expiryDate, Insurer insurer) {
        lhm.ocl.Ocl.inv("BR08", coverage >= 0, "coverage must not be negative");
        lhm.ocl.Ocl.multiplicity("BR08", insurer == null ? 0 : 1, 1, 1, "InsurancePolicy.insurer");
        this.policyNo = policyNo;
        this.coverage = coverage;
        this.expiryDate = expiryDate;
        this.insurer = insurer;
    }

    /** A policy is valid until (and including) its expiry date. */
    public boolean validate() {
        return expiryDate != null && !expiryDate.isBefore(LocalDate.now());
    }

    public String getPolicyNo() { return policyNo; }
    public double getCoverage() { return coverage; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public Insurer getInsurer() { return insurer; }
}