package com.nunegal.backenddevtest.client;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;

import com.nunegal.backenddevtest.config.ProductApiProperties;
import com.nunegal.backenddevtest.dto.ProductDetail;
import com.nunegal.backenddevtest.exception.ProductNotFoundException;
import com.nunegal.backenddevtest.exception.UpstreamTimeoutException;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class ProductClientTest {

    private DisposableServer mockServer;
    private ProductClient client;

    @BeforeEach
    void setUp() {
        mockServer = HttpServer.create()
                .host("127.0.0.1")
                .port(0)
                .route(routes -> routes
                        .get("/product/1/similarids", (request, response) -> json(response, "[2,3,4]"))
                        .get("/product/2", (request, response) -> json(response,
                                "{\"id\":\"2\",\"name\":\"Dress\",\"price\":19.99,\"availability\":true}"))
                        .get("/product/missing/similarids", (request, response) -> response.status(404).send())
                        .get("/product/slow", (request, response) -> response
                                .header(HttpHeaderNames.CONTENT_TYPE, HttpHeaderValues.APPLICATION_JSON)
                                .sendString(Mono.delay(Duration.ofMillis(300))
                                        .map(ignored -> "{\"id\":\"slow\",\"name\":\"Slow\",\"price\":1,\"availability\":true}"))))
                .bindNow();

        client = newClient(Duration.ofSeconds(2));
    }

    @AfterEach
    void tearDown() {
        if (mockServer != null) {
            mockServer.disposeNow();
        }
    }

    @Test
    void readsNumericSimilarIdsAsContractStrings() {
        StepVerifier.create(client.getSimilarProductIds("1"))
                .assertNext(ids -> assertThat(ids).containsExactly("2", "3", "4"))
                .verifyComplete();
    }

    @Test
    void readsProductDetail() {
        StepVerifier.create(client.getProductDetail("2"))
                .assertNext(product -> assertThat(product).isEqualTo(new ProductDetail(
                        "2",
                        "Dress",
                        new BigDecimal("19.99"),
                        true)))
                .verifyComplete();
    }

    @Test
    void mapsSimilarIdsNotFoundToDomainException() {
        StepVerifier.create(client.getSimilarProductIds("missing"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class))
                .verify();
    }

    @Test
    void stopsWaitingWhenProductApiExceedsTimeout() {
        ProductClient shortTimeoutClient = newClient(Duration.ofMillis(50));

        StepVerifier.create(shortTimeoutClient.getProductDetail("slow"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(UpstreamTimeoutException.class))
                .verify();
    }

    private ProductClient newClient(Duration responseTimeout) {
        String baseUrl = "http://127.0.0.1:" + mockServer.port();
        ProductApiProperties properties = new ProductApiProperties(
                URI.create(baseUrl),
                Duration.ofSeconds(1),
                responseTimeout);
        return new ProductClient(WebClient.create(baseUrl), properties);
    }

    private reactor.netty.NettyOutbound json(
            reactor.netty.http.server.HttpServerResponse response,
            String body) {
        return response
                .header(HttpHeaderNames.CONTENT_TYPE, HttpHeaderValues.APPLICATION_JSON)
                .sendString(Mono.just(body));
    }
}
