/*
ExceptionThrowShouldUseContext


*/

package com.puppycrawl.tools.checkstyle.checks.coding.exceptionthrowshouldusecontext;

public class InputExceptionThrowShouldUseContextConstantField {
    private static final String PREFIX = "unable to parse";
    private static String staticContext = "static context";
    private final String instanceContext = "instance context";

    static void parseWithConstantOnly(String input) {
        try {
            Integer.parseInt(input);
        }
        catch (NumberFormatException exc) {
            // violation below 'Exception throw should always use context variables.'
            throw new IllegalArgumentException(PREFIX, exc);
        }
    }

    void parseWithConstantAlias(String input) {
        try {
            Integer.parseInt(input);
        }
        catch (NumberFormatException exc) {
            final String message = PREFIX + " (" + exc.getClass().getSimpleName() + ")";
            // violation below 'Exception throw should always use context variables.'
            throw new IllegalArgumentException(message, exc);
        }
    }

    static void parseWithStaticField(String input) {
        try {
            Integer.parseInt(input);
        }
        catch (NumberFormatException exc) {
            throw new IllegalArgumentException(PREFIX + ": " + staticContext, exc);
        }
    }

    void parseWithInstanceField(String input) {
        try {
            Integer.parseInt(input);
        }
        catch (NumberFormatException exc) {
            throw new IllegalArgumentException(PREFIX + ": " + instanceContext, exc);
        }
    }

    static class ConstantsOnly {
        private static final String MESSAGE = "operation failed";

        static void run() {
            try {
                Integer.parseInt("invalid");
            }
            catch (NumberFormatException exc) {
                throw new IllegalArgumentException(MESSAGE, exc);
            }
        }
    }
}
