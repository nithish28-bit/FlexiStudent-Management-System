package com.flexistudent.exception;

/**
 * Thrown when credentials fail or account is disabled.
 */
public class AuthenticationException extends FlexiException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
