package com.victorvsi.stockmanager.common.exception;

/** A request parameter that is well formed but inconsistent with another one. */
public class InvalidParameterException extends RuntimeException {

    private final String parameter;

    public InvalidParameterException(String parameter, String message) {
        super(message);
        this.parameter = parameter;
    }

    public String getParameter() {
        return parameter;
    }
}
