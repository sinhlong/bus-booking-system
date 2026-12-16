package com.busbooking.bus_booking_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Small helpers so every service returns a clear HTTP error
 * (400 / 404 / 409) with a message, instead of "200 OK" with an empty body.
 */
public final class ApiErrors {

    private ApiErrors() {
    }

    public static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw badRequest(message);
        }
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Cambodian-style phone: 8 to 10 digits, may start with 0 or +855. */
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.trim().matches("^(\\+855|0)?[0-9]{8,10}$");
    }
}
