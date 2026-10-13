package com.flexistudent.exception;

/**
 * Base unchecked exception for all FlexiStudent application errors.
 */
public class FlexiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public FlexiException(String message) {
        super(message);
    }

    public FlexiException(String message, Throwable cause) {
        super(message, cause);
    }
}
