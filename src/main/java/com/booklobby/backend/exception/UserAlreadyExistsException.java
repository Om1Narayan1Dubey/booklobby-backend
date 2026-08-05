package com.booklobby.backend.exception;

// 1. By extending RuntimeException, we allow Spring Boot to interrupt the code
// anytime this specific error happens.
public class UserAlreadyExistsException extends RuntimeException {

    // 2. This constructor allows us to pass a custom, customer-facing message
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}