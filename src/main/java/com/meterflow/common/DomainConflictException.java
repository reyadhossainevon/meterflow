package com.meterflow.common;

/**
 * Thrown when an operation conflicts with existing state or immutability rules.
 */
public class DomainConflictException extends RuntimeException {

    public DomainConflictException(String message) {
        super(message);
    }
}
