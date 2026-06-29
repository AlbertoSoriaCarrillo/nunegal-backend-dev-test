package com.nunegal.backenddevtest.exception;

public class UpstreamServiceException extends RuntimeException {

    public UpstreamServiceException(String operation, int statusCode) {
        super("Product API failed while " + operation + " (status " + statusCode + ")");
    }

    public UpstreamServiceException(String operation, Throwable cause) {
        super("Product API failed while " + operation, cause);
    }
}
