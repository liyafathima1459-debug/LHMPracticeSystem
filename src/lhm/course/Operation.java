package lhm.course;

/** Surgical operation: surgeon's fee plus theatre fee per hour. */
public class Operation extends Service {

    private final double surgeonFee;
    private final double theatreFeePerHour;
    private final double hours;

    public Operation(String serviceId, String description, double surgeonFee,
                     double theatreFeePerHour, double hours) {
        super(serviceId, description, null);
        requireNonNegative(surgeonFee, "surgeon fee");
        requireNonNegative(theatreFeePerHour, "theatre fee");
        requireNonNegative(hours, "hours");
        this.surgeonFee = surgeonFee;
        this.theatreFeePerHour = theatreFeePerHour;
        this.hours = hours;
    }

    @Override
    public double calculateCharge() {
        return surgeonFee + theatreFeePerHour * hours;
    }
}