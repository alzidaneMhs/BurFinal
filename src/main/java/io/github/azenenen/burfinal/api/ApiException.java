package io.github.azenenen.burfinal.api;

/** Something was not possible at the moment. The message says why, in words for people. */
public class ApiException extends Exception {

    private static final long serialVersionUID = 1;

    public ApiException(String reason) {
        super(reason);
    }
}
