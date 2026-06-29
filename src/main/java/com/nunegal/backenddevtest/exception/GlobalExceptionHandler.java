package com.nunegal.backenddevtest.exception;

import java.time.Instant;

import com.nunegal.backenddevtest.dto.ApiErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            ProductNotFoundException exception,
            ServerWebExchange exchange) {
        log.debug("Product request could not be completed: {}", exception.getMessage());
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), exchange);
    }

    @ExceptionHandler(UpstreamTimeoutException.class)
    public ResponseEntity<ApiErrorResponse> handleUpstreamTimeout(
            UpstreamTimeoutException exception,
            ServerWebExchange exchange) {
        log.warn("{}", exception.getMessage());
        return response(HttpStatus.GATEWAY_TIMEOUT, exception.getMessage(), exchange);
    }

    @ExceptionHandler(UpstreamServiceException.class)
    public ResponseEntity<ApiErrorResponse> handleUpstreamFailure(
            UpstreamServiceException exception,
            ServerWebExchange exchange) {
        log.warn("{}", exception.getMessage());
        return response(HttpStatus.BAD_GATEWAY, exception.getMessage(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception exception,
            ServerWebExchange exchange) {
        log.error("Unexpected error while serving {}", exchange.getRequest().getPath(), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected internal error", exchange);
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status,
            String message,
            ServerWebExchange exchange) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                exchange.getRequest().getPath().value());
        return ResponseEntity.status(status).body(body);
    }
}
