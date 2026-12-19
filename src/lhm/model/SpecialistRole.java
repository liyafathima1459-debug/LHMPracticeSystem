package lhm.model;

/**
 * Role of a specialist who joins a complex course (A1 enumeration SpecialistRole).
 * Each role carries its fee, so adding a specialist changes the estimate
 * (alternative flow 5b: "specialists added, estimate recalculated").
 */
public enum SpecialistRole {
    SURGEON(400.0), CONSULTANT(200.0);

    private final double fee;

    SpecialistRole(double fee) {
        this.fee = fee;
    }

    public double getFee() {
        return fee;
    }
}
