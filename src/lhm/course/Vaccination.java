package lhm.course;

/** Vaccination: price per dose times number of doses, plus a variable additional fee. */
public class Vaccination extends Service {

    private final double pricePerDose;
    private final int doses;
    private final double additionalFee;

    public Vaccination(String serviceId, String description, String vaccine,
                       double pricePerDose, int doses, double additionalFee) {
        super(serviceId, description, vaccine);
        requireNonNegative(pricePerDose, "price per dose");
        requireNonNegative(doses, "doses");
        requireNonNegative(additionalFee, "additional fee");
        this.pricePerDose = pricePerDose;
        this.doses = doses;
        this.additionalFee = additionalFee;
    }

    @Override
    public double calculateCharge() {
        return pricePerDose * doses + additionalFee;
    }
}