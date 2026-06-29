package com.nunegal.backenddevtest.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import com.nunegal.backenddevtest.client.ProductClient;
import com.nunegal.backenddevtest.config.SimilarProductsProperties;
import com.nunegal.backenddevtest.dto.ProductDetail;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimilarProductsServiceTest {

    @Test
    void keepsSimilarIdsOrderAlthoughDetailsFinishOutOfOrder() {
        ProductClient client = mock(ProductClient.class);
        SimilarProductsService service = new SimilarProductsService(
                client,
                new SimilarProductsProperties(3));

        when(client.getSimilarProductIds("1"))
                .thenReturn(Mono.just(List.of("2", "3", "4")));
        when(client.getProductDetail("2"))
                .thenReturn(delayedProduct("2", 60));
        when(client.getProductDetail("3"))
                .thenReturn(delayedProduct("3", 5));
        when(client.getProductDetail("4"))
                .thenReturn(delayedProduct("4", 20));

        StepVerifier.create(service.getSimilarProducts("1"))
                .assertNext(products -> assertThat(products)
                        .extracting(ProductDetail::id)
                        .containsExactly("2", "3", "4"))
                .verifyComplete();
    }

    private Mono<ProductDetail> delayedProduct(String id, long delayMillis) {
        ProductDetail product = new ProductDetail(
                id,
                "Product " + id,
                new BigDecimal("10.00"),
                true);
        return Mono.delay(Duration.ofMillis(delayMillis)).thenReturn(product);
    }
}
