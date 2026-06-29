package com.nunegal.backenddevtest.service;

import java.util.List;

import com.nunegal.backenddevtest.client.ProductClient;
import com.nunegal.backenddevtest.config.SimilarProductsProperties;
import com.nunegal.backenddevtest.dto.ProductDetail;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class SimilarProductsService {

    private final ProductClient productClient;
    private final SimilarProductsProperties properties;

    public SimilarProductsService(
            ProductClient productClient,
            SimilarProductsProperties properties) {
        this.productClient = productClient;
        this.properties = properties;
    }

    public Mono<List<ProductDetail>> getSimilarProducts(String productId) {
        return productClient.getSimilarProductIds(productId)
                .flatMapMany(Flux::fromIterable)
                .flatMapSequential(
                        productClient::getProductDetail,
                        properties.detailConcurrency())
                .collectList();
    }
}
