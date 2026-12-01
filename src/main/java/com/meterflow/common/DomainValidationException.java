package com.meterflow.common;

/**
 * Thrown when domain invariants or pricing inputs are invalid.
 */
public class DomainValidationException extends RuntimeException {

    public DomainValidationException(String message) {
        super(message);
    }
}
