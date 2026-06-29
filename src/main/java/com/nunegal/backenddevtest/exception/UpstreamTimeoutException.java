package com.nunegal.backenddevtest.exception;

public class UpstreamTimeoutException extends RuntimeException {

    public UpstreamTimeoutException(String operation, Throwable cause) {
        super("Product API timed out while " + operation, cause);
    }
}
