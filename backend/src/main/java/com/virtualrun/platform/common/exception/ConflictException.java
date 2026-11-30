package com.virtualrun.platform.common.exception;

/**
 * Thrown when an operation violates a uniqueness or business-state conflict.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
