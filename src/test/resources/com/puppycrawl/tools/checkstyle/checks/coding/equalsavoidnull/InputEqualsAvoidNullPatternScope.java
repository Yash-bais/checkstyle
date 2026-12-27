/*
EqualsAvoidNull
ignoreEqualsIgnoreCase = (default)false


*/

package com.puppycrawl.tools.checkstyle.checks.coding.equalsavoidnull;

public class InputEqualsAvoidNullPatternScope {
    private Object s = "field";
    private String t = "field";

    void patternShadowsFieldInsideScope(Object o) {
        if (o instanceof String s) {
            System.out.println(s.equals("inside")); // violation 'left .* of .* equals'
        }
        System.out.println(s.equals("outside"));
    }

    void nonStringPatternDoesNotHideStringField(Object o) {
        if (o instanceof Integer t) {
            System.out.println(t.equals("inside"));
        }
        System.out.println(t.equals("outside")); // violation 'left .* of .* equals'
    }

    void patternInsideScope(Object o) {
        if (o instanceof String t) {
            System.out.println(t.equals("inside")); // violation 'left .* of .* equals'
        }
        System.out.println(t.equals("outside")); // violation 'left .* of .* equals'
    }

    void negatedGuard(Object o) {
        if (!(o instanceof String s)) {
            return;
        }
        System.out.println(s.equals("afterGuard")); // violation 'left .* of .* equals'
    }

    void negatedGuardWithoutTermination(Object o) {
        if (!(o instanceof String s)) {
            System.out.println("not matched");
        }
        System.out.println(s.equals("outside"));
    }

    void whileScope(Object o) {
        while (o instanceof String s) {
            System.out.println(s.equals("inside")); // violation 'left .* of .* equals'
        }
        System.out.println(s.equals("outside"));
    }

    void forScope(Object o) {
        for (; o instanceof String s; ) {
            System.out.println(s.equals("inside")); // violation 'left .* of .* equals'
        }
        System.out.println(s.equals("outside"));
    }

    void ternaryScope(Object o) {
        String value = o instanceof String s ? s : "";
        System.out.println(s.equals("outside"));
    }

    void shortCircuitScope(Object o) {
        boolean result = o instanceof String s
                && s.equals("inside"); // violation 'left .* of .* equals'
        System.out.println(s.equals("outside"));
    }

    void sequentialPatternScopes(Object first, Object second) {
        if (first instanceof String s) {
            System.out.println(s.equals("first")); // violation 'left .* of .* equals'
        }
        if (second instanceof Integer s) {
            System.out.println(s.equals("second"));
        }
    }

    Object capturedPattern(Object o) {
        if (o instanceof String s) {
            return new Object() {
                int length() {
                    return s.equals("captured") ? 1 : 0; // violation 'left .* of .* equals'
                }
            };
        }
        return null;
    }

    Object innerFieldShadowsCapturedPattern(Object o) {
        if (o instanceof String s) {
            return new Object() {
                private Object s = "inner";

                int length() {
                    return s.equals("inner") ? 1 : 0;
                }
            };
        }
        return null;
    }

    Object innerStringFieldShadowsCapturedPattern(Object o) {
        if (o instanceof Integer s) {
            return new Object() {
                private String s = "inner";

                int length() {
                    return s.equals("inner") ? 1 : 0; // violation 'left .* of .* equals'
                }
            };
        }
        return null;
    }

    void innerLocalShadowsCapturedPattern(Object o) {
        if (o instanceof String s) {
            new Object() {
                int length() {
                    Object s = "inner";
                    return s.equals("inner") ? 1 : 0;
                }
            };
        }
    }

    void switchPatterns(Object o) {
        switch (o) {
            // violation below 'left .* of .* equals'
            case String s when s.equals("guard") -> System.out.println("guard");
            // violation below 'left .* of .* equals'
            case String s -> System.out.println(s.equals("body"));
            default -> System.out.println("other");
        }
    }

    void switchGuardPatternScope(Object o) {
        switch (o) {
            case Object x when x instanceof String s
                    && s.equals("x") // violation 'left .* of .* equals'
                    -> System.out.println("match");
            default -> System.out.println("other");
        }
    }

    void switchGuardPatternNotInScope(Object o) {
        switch (o) {
            case Object x when x instanceof String s || s.equals("outOfScope") ->
                    System.out.println("match");
            case Object x when !(x instanceof String s) -> System.out.println(s.equals("negated"));
            default -> System.out.println("other");
        }
    }

    void switchGuardNegatedPatternInScope(Object o) {
        switch (o) {
            case Object x when !(x instanceof String s)
                    || s.equals("x") // violation 'left .* of .* equals'
                    -> System.out.println("match");
            default -> System.out.println("other");
        }
    }

    void switchGuardPatternShadowsField(Object o) {
        switch (o) {
            case Object x when x instanceof Integer t && t.equals("guard") ->
                    System.out.println("match");
            default -> System.out.println("other");
        }
    }
}
