package com.recycleconnect.exceptions;

public class NotFoundException extends AppException {
    public NotFoundException(String message) {
        super(404, message);
    }
}
