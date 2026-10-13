package com.flexistudent.exception;

/**
 * Thrown when an operation violates a business lifecycle rule
 * (e.g. submitting after deadline, submitting to a closed form, duplicate submission).
 */
public class BusinessRuleException extends FlexiException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
