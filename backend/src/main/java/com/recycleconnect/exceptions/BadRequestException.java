package com.recycleconnect.exceptions;

public class BadRequestException extends AppException {
    public BadRequestException(String message) {
        super(400, message);
    }
}
