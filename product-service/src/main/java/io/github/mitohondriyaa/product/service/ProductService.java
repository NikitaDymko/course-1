package io.github.mitohondriyaa.product.service;

import io.github.mitohondriyaa.product.dto.PageResponse;
import io.github.mitohondriyaa.product.dto.ProductRequest;
import io.github.mitohondriyaa.product.dto.ProductResponse;
import io.github.mitohondriyaa.product.event.ProductCreatedEvent;
import io.github.mitohondriyaa.product.event.ProductDeletedEvent;
import io.github.mitohondriyaa.product.exception.NotFoundException;
import io.github.mitohondriyaa.product.model.Product;
import io.github.mitohondriyaa.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductService {
    // Префиксы ключей Redis: кэш и счётчик делят один инстанс,
    // поэтому их ключи обязаны быть разными.
    private static final String CACHE_KEY_PREFIX = "product:cache:";
    private static final String COUNTER_KEY_PREFIX = "product:views:";
    // Верхняя граница размера страницы: защита от запроса «дайте всё».
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;
    private final RedisCacheService redisCacheService;
    private final RedisCounterService redisCounterService;
    private final OutboxService outboxService;
    @Value("${cache.threshold}")
    private Integer cacheThreshold;

    public ProductResponse createProduct(ProductRequest productRequest) {
        Product product = Product.builder()
                .sku(productRequest.sku())
                .name(productRequest.name())
                .description(productRequest.description())
                .price(productRequest.price())
                .warrantyMonths(productRequest.warrantyMonths())
                .attributes(normalizeAttributes(productRequest.attributes()))
                .build();

        productRepository.save(product);

        ProductCreatedEvent productCreatedEvent = new ProductCreatedEvent();
        productCreatedEvent.setProductId(product.getId());

        outboxService.save("product-created", "ProductCreatedEvent", productCreatedEvent);

        return toResponse(product);
    }

    /**
     * Страница каталога с сортировкой по id.
     */
    public PageResponse<ProductResponse> getAllProducts(int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Product> products = productRepository.findAll(pageable);
        return PageResponse.of(products, this::toResponse);
    }

    public PageResponse<ProductResponse> searchBySkuPrefix(String prefix, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Product> products = productRepository.findBySkuStartingWith(prefix, pageable);
        return PageResponse.of(products, this::toResponse);
    }

    /**
     * Ограничивает номер и размер страницы допустимыми значениями.
     */
    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "id"));
    }

    public ProductResponse getProductById(String id) {
        // Кэш и счётчик живут в одном Redis, поэтому ключи разведены по префиксам:
        // иначе INCR счётчика создаёт ключ с тем же именем, что и ключ кэша.
        String cacheKey = CACHE_KEY_PREFIX + id;
        String counterKey = COUNTER_KEY_PREFIX + id;

        Object cached = redisCacheService.getValue(cacheKey);

        if (cached != null) {
            return (ProductResponse) cached;
        }

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found"));
        ProductResponse productResponse = toResponse(product);

        Long count = redisCounterService.incrementAndGet(counterKey);

        if (count >= cacheThreshold) {
            redisCacheService.setValue(cacheKey, productResponse);
        }

        return productResponse;
    }

    public ProductResponse updateProductById(String id, ProductRequest productRequest) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found"));

        product.setSku(productRequest.sku());
        product.setName(productRequest.name());
        product.setDescription(productRequest.description());
        product.setPrice(productRequest.price());
        product.setWarrantyMonths(productRequest.warrantyMonths());
        product.setAttributes(normalizeAttributes(productRequest.attributes()));

        productRepository.save(product);

        ProductResponse productResponse = toResponse(product);

        redisCacheService.delete(CACHE_KEY_PREFIX + id);
        redisCounterService.delete(COUNTER_KEY_PREFIX + id);

        return productResponse;
    }

    public void deleteProductById(String id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found"));

        productRepository.delete(product);

        redisCacheService.delete(CACHE_KEY_PREFIX + id);
        redisCounterService.delete(COUNTER_KEY_PREFIX + id);

        ProductDeletedEvent productDeletedEvent = new ProductDeletedEvent();
        productDeletedEvent.setProductId(product.getId());

        outboxService.save("product-deleted", "ProductDeletedEvent", productDeletedEvent);
    }

    public BigDecimal findPriceById(String id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found"));

        return product.getPrice();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getSku(),
            product.getName(),
            product.getDescription(),
            product.getPrice(),
            product.getWarrantyMonths(),
            product.getAttributes()
        );
    }

    private Map<String, String> normalizeAttributes(Map<String, String> attributes) {
        Map<String, String> result = new LinkedHashMap<>();

        if (attributes == null) {
            return result;
        }

        attributes.forEach((key, value) -> {
            if (key == null || key.isBlank()) {
                return;
            }

            result.put(key.trim(), value == null ? "" : value.trim());
        });

        return result;
    }
}
