package com.unirental.model;

/**
 * Error khusus untuk input yang tidak valid.
 * Turunan IllegalArgumentException (padanan ValueError di Python).
 */
public class ValidasiException extends IllegalArgumentException {
    public ValidasiException(String message) {
        super(message);
    }
}
