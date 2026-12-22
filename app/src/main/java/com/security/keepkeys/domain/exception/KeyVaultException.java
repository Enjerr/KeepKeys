package com.security.keepkeys.domain.exception;

/**
 * Unchecked domain exception for vault persistence and integrity errors.
 */
public class KeyVaultException extends RuntimeException {

    public KeyVaultException(String message) {
        super(message);
    }

    public KeyVaultException(String message, Throwable cause) {
        super(message, cause);
    }
}
