package com.recycleconnect.exceptions;

import java.util.Collections;
import java.util.Map;

public class ValidationException extends AppException {
    private final Map<String, String> fieldErrors;

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(422, message);
        this.fieldErrors = fieldErrors != null ? fieldErrors : Collections.emptyMap();
    }

    public ValidationException(String message) {
        this(message, Collections.emptyMap());
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
