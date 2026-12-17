package com.recycleconnect.exceptions;

public class ConflictException extends AppException {
    public ConflictException(String message) {
        super(409, message);
    }
}
