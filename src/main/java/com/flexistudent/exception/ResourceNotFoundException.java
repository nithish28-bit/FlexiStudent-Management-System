package com.flexistudent.exception;

/**
 * Thrown when an expected entity cannot be found.
 */
public class ResourceNotFoundException extends FlexiException {
    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
