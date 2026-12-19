package lhm.course;

/**
 * Percentage surcharge set by the insurer (alternative flow 5a).
 * amount is unused (0); rate is a fraction, e.g. 0.10 = 10 %.
 */
public class InsuranceSurcharge extends CostAdjustment {

    private final double rate;

    public InsuranceSurcharge(double rate) {
        super(0);
        lhm.ocl.Ocl.inv("BR02", rate >= 0, "surcharge rate must not be negative");
        this.rate = rate;
    }

    @Override
    public double apply(double estimate) {
        return estimate * (1 + rate);
    }

    public double getRate() {
        return rate;
    }
}