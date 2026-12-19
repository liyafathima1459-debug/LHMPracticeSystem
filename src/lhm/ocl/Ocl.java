package lhm.ocl;

/**
 * Small helper that turns an OCL expression into a runtime check.
 * Every guard in the system calls one of these methods with the rule id,
 * so pre-conditions, post-conditions and invariants all read the same way:
 *
 *   Ocl.pre("BR04", status == CourseStatus.PENDING, "course must be PENDING");
 */
public final class Ocl {

    private Ocl() {
        // utility class: no instances
    }

    /** Pre-condition: must hold when an operation is called. */
    public static void pre(String ruleId, boolean condition, String message) {
        check(ruleId, condition, "pre-condition failed: " + message);
    }

    /** Post-condition: must hold when an operation returns. */
    public static void post(String ruleId, boolean condition, String message) {
        check(ruleId, condition, "post-condition failed: " + message);
    }

    /** Invariant: must hold for every object of the class at all times. */
    public static void inv(String ruleId, boolean condition, String message) {
        check(ruleId, condition, "invariant failed: " + message);
    }

    /** Multiplicity: the number of linked objects must be within the bounds. */
    public static void multiplicity(String ruleId, int size, int lower, int upper, String role) {
        boolean ok = size >= lower && (upper < 0 || size <= upper);
        String bound = lower + ".." + (upper < 0 ? "*" : String.valueOf(upper));
        check(ruleId, ok, "multiplicity failed: " + role + " has " + size + ", expected " + bound);
    }

    private static void check(String ruleId, boolean condition, String message) {
        if (!condition) {
            throw new ConstraintViolationException(ruleId, message);
        }
    }
}
