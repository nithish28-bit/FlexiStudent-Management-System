package com.flexistudent.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thrown when user or form input fails validation checks.
 */
public class ValidationException extends FlexiException {
    private static final long serialVersionUID = 1L;

    private final List<String> errorMessages;

    public ValidationException(String message) {
        super(message);
        this.errorMessages = List.of(message);
    }

    public ValidationException(List<String> errors) {
        super(errors != null && !errors.isEmpty() ? String.join("; ", errors) : "Validation failed");
        this.errorMessages = errors != null ? new ArrayList<>(errors) : new ArrayList<>();
    }

    public List<String> getErrorMessages() {
        return Collections.unmodifiableList(errorMessages);
    }
}
