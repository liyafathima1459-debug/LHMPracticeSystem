package lhm.course;

/** Consultation or check-up: charged per started 30-minute block. */
public class Consultation extends Service {

    private final double ratePer30Min;
    private final int minutes;

    public Consultation(String serviceId, String description, double ratePer30Min, int minutes) {
        super(serviceId, description, null);
        requireNonNegative(ratePer30Min, "rate");
        requireNonNegative(minutes, "minutes");
        this.ratePer30Min = ratePer30Min;
        this.minutes = minutes;
    }

    @Override
    public double calculateCharge() {
        int blocks = (minutes + 29) / 30; // round up to the next 30-minute block
        return blocks * ratePer30Min;
    }
}