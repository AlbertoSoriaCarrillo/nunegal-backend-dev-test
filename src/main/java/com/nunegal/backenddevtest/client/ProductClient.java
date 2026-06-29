package com.nunegal.backenddevtest.client;

import java.util.List;
import java.util.concurrent.TimeoutException;

import com.nunegal.backenddevtest.config.ProductApiProperties;
import com.nunegal.backenddevtest.dto.ProductDetail;
import com.nunegal.backenddevtest.exception.ProductNotFoundException;
import com.nunegal.backenddevtest.exception.UpstreamServiceException;
import com.nunegal.backenddevtest.exception.UpstreamTimeoutException;
import io.netty.channel.ConnectTimeoutException;
import io.netty.handler.timeout.ReadTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class ProductClient {

    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);
    private static final ParameterizedTypeReference<List<String>> STRING_LIST = new ParameterizedTypeReference<>() {
    };

    private final WebClient webClient;
    private final ProductApiProperties properties;

    public ProductClient(WebClient productWebClient, ProductApiProperties properties) {
        this.webClient = productWebClient;
        this.properties = properties;
    }

    public Mono<List<String>> getSimilarProductIds(String productId) {
        String operation = "loading similar ids for product '" + productId + "'";
        log.debug("Requesting similar product ids for {}", productId);

        Mono<List<String>> request = webClient.get()
                .uri("/product/{productId}/similarids", productId)
                .retrieve()
                .onStatus(status -> status.value() == 404,
                        response -> notFound(response, productId))
                .onStatus(HttpStatusCode::isError,
                        response -> upstreamError(response, operation))
                .bodyToMono(STRING_LIST)
                .defaultIfEmpty(List.of())
                .map(List::copyOf);

        return guard(request, operation);
    }

    public Mono<ProductDetail> getProductDetail(String productId) {
        String operation = "loading detail for product '" + productId + "'";
        log.debug("Requesting product detail for {}", productId);

        Mono<ProductDetail> request = webClient.get()
                .uri("/product/{productId}", productId)
                .retrieve()
                .onStatus(status -> status.value() == 404,
                        response -> notFound(response, productId))
                .onStatus(HttpStatusCode::isError,
                        response -> upstreamError(response, operation))
                .bodyToMono(ProductDetail.class)
                .switchIfEmpty(Mono.error(new UpstreamServiceException(
                        operation,
                        new IllegalStateException("Product API returned an empty body"))));

        return guard(request, operation);
    }

    private Mono<? extends Throwable> notFound(ClientResponse response, String productId) {
        return response.releaseBody().thenReturn(new ProductNotFoundException(productId));
    }

    private Mono<? extends Throwable> upstreamError(ClientResponse response, String operation) {
        int statusCode = response.statusCode().value();
        return response.releaseBody().thenReturn(new UpstreamServiceException(operation, statusCode));
    }

    private <T> Mono<T> guard(Mono<T> request, String operation) {
        return request
                .timeout(properties.responseTimeout())
                .onErrorMap(this::isTimeout,
                        error -> new UpstreamTimeoutException(operation, error))
                .onErrorMap(error -> !isExpected(error),
                        error -> new UpstreamServiceException(operation, error));
    }

    private boolean isExpected(Throwable error) {
        return error instanceof ProductNotFoundException
                || error instanceof UpstreamServiceException
                || error instanceof UpstreamTimeoutException;
    }

    private boolean isTimeout(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof TimeoutException
                    || current instanceof ReadTimeoutException
                    || current instanceof ConnectTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
