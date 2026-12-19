package lhm.course;

/** Medicine or tablets: unit price times quantity. substance is used for allergy checks. */
public class Medicine extends Service {

    private final double unitPrice;
    private final int quantity;

    public Medicine(String serviceId, String description, String substance, double unitPrice, int quantity) {
        super(serviceId, description, substance);
        requireNonNegative(unitPrice, "unit price");
        requireNonNegative(quantity, "quantity");
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    @Override
    public double calculateCharge() {
        return unitPrice * quantity;
    }
}