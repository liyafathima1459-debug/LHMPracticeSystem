package lhm.course;

/**
 * Abstract change to a course estimate (A1: CostAdjustment, in italics).
 * New kinds of fee (e.g. a charge from another hospital) can be added as
 * subclasses without changing TreatmentCourse (open/closed principle).
 */
public abstract class CostAdjustment {

    private final double amount;

    protected CostAdjustment(double amount) {
        lhm.ocl.Ocl.inv("BR02", amount >= 0, "adjustment amount must not be negative");
        this.amount = amount;
    }

    /** Returns the new estimate after this adjustment is applied. */
    public abstract double apply(double estimate);

    public double getAmount() {
        return amount;
    }
}