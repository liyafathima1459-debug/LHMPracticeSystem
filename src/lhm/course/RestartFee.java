package lhm.course;

/** Fixed fee for re-starting an existing treatment (alternative flow 5c). */
public class RestartFee extends CostAdjustment {

    public RestartFee(double amount) {
        super(amount);
    }

    @Override
    public double apply(double estimate) {
               return estimate + getAmount();
    }
}
