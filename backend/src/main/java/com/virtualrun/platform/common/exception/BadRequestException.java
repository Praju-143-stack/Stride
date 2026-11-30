package com.virtualrun.platform.common.exception;

/**
 * Thrown when client input fails business-level validation rules.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
