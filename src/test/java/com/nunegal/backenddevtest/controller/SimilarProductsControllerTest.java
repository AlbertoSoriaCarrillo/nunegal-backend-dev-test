package com.nunegal.backenddevtest.controller;

import java.math.BigDecimal;
import java.util.List;

import com.nunegal.backenddevtest.dto.ProductDetail;
import com.nunegal.backenddevtest.exception.GlobalExceptionHandler;
import com.nunegal.backenddevtest.exception.ProductNotFoundException;
import com.nunegal.backenddevtest.service.SimilarProductsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimilarProductsControllerTest {

    private SimilarProductsService service;
    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        service = mock(SimilarProductsService.class);
        webTestClient = WebTestClient
                .bindToController(new SimilarProductsController(service))
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsSimilarProducts() {
        when(service.getSimilarProducts("1")).thenReturn(Mono.just(List.of(
                new ProductDetail("2", "Dress", new BigDecimal("19.99"), true),
                new ProductDetail("3", "Blazer", new BigDecimal("29.99"), false))));

        webTestClient.get()
                .uri("/product/1/similar")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith("application/json")
                .expectBody()
                .jsonPath("$[0].id").isEqualTo("2")
                .jsonPath("$[0].name").isEqualTo("Dress")
                .jsonPath("$[0].price").isEqualTo(19.99)
                .jsonPath("$[0].availability").isEqualTo(true)
                .jsonPath("$[1].id").isEqualTo("3")
                .jsonPath("$[1].availability").isEqualTo(false);
    }

    @Test
    void returnsNotFoundWhenOriginalProductDoesNotExist() {
        when(service.getSimilarProducts("missing"))
                .thenReturn(Mono.error(new ProductNotFoundException("missing")));

        webTestClient.get()
                .uri("/product/missing/similar")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.path").isEqualTo("/product/missing/similar");
    }
}
