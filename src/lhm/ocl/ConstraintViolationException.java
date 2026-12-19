package lhm.ocl;

/**
 * Thrown when an OCL constraint (invariant, pre-condition, post-condition
 * or multiplicity) from the UC-01 business rules catalogue is broken.
 * The rule id (e.g. "BR04") links the failure back to the OCL statement
 * in the report, so a failed test or log entry is traceable to its rule.
 */
public class ConstraintViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String ruleId;

    public ConstraintViolationException(String ruleId, String message) {
        super("[" + ruleId + "] " + message);
        this.ruleId = ruleId;
    }

    public String getRuleId() {
        return ruleId;
    }
}