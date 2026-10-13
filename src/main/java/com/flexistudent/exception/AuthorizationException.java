package com.flexistudent.exception;

/**
 * Thrown when an authenticated user attempts an action outside their role or ownership permissions.
 */
public class AuthorizationException extends FlexiException {
    private static final long serialVersionUID = 1L;

    public AuthorizationException(String message) {
        super(message);
    }
}
