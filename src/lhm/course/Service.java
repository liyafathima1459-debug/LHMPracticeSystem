package lhm.course;

import lhm.ocl.Ocl;

/**
 * Abstract billable item of a treatment course (A1: Service, in italics).
 * Each subclass decides how its charge is worked out, so TreatmentCourse can
 * total any mix of services without knowing their concrete types (polymorphism).
 *
 * OCL BR02 (invariant): context Service inv: self.calculateCharge() >= 0
 */
public abstract class Service {

    private final String serviceId;
    private final String description;
    private final String substance; // active substance, used for allergy checks (may be null)

    protected Service(String serviceId, String description, String substance) {
        Ocl.pre("BR10", serviceId != null && description != null, "service id and description are required");
        this.serviceId = serviceId;
        this.description = description;
        this.substance = substance;
    }

    /** Price of this service; every subclass must define its own rule. */
    public abstract double calculateCharge();

    /** Guard used by subclasses for non-negative inputs. */
    protected static void requireNonNegative(double value, String what) {
        Ocl.inv("BR02", value >= 0, what + " must not be negative");
    }

    public String getServiceId() { return serviceId; }
    public String getDescription() { return description; }
    public String getSubstance() { return substance; }

    @Override
    public String toString() {
        return String.format("%s %s (%.2f)", getClass().getSimpleName(), description, calculateCharge());
    }
}