package com.nunegal.backenddevtest.config;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "product-api")
public record ProductApiProperties(
        URI baseUrl,
        Duration connectTimeout,
        Duration responseTimeout) {

    public ProductApiProperties {
        Objects.requireNonNull(baseUrl, "product-api.base-url is required");
        requirePositive(connectTimeout, "product-api.connect-timeout");
        requirePositive(responseTimeout, "product-api.response-timeout");
    }

    private static void requirePositive(Duration value, String property) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(property + " must be greater than zero");
        }
    }
}
