package com.shop.loyalty.catalog;

import com.shop.loyalty.catalog.CatalogDtos.NameRequest;
import com.shop.loyalty.catalog.CatalogDtos.NamedRef;
import com.shop.loyalty.catalog.CatalogDtos.ProductRequest;
import com.shop.loyalty.catalog.CatalogDtos.ProductResponse;
import com.shop.loyalty.common.NotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @GetMapping("/brands")
    public List<NamedRef> brands() {
        return brandRepository.findAllByOrderByNameAsc().stream().map(NamedRef::of).toList();
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedRef createBrand(@Valid @RequestBody NameRequest request) {
        return NamedRef.of(brandRepository.save(new Brand(request.name().trim())));
    }

    @GetMapping("/categories")
    public List<NamedRef> categories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(NamedRef::of).toList();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedRef createCategory(@Valid @RequestBody NameRequest request) {
        return NamedRef.of(categoryRepository.save(new Category(request.name().trim())));
    }

    @GetMapping("/products")
    @Transactional(readOnly = true)
    public List<ProductResponse> products() {
        return productRepository.findAllByOrderByNameAsc().stream().map(ProductResponse::of).toList();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> new NotFoundException("Brand", request.brandId()));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Category", request.categoryId()));
        Product product = new Product(request.sku().trim(), request.name().trim(), brand, category, request.price());
        return ProductResponse.of(productRepository.save(product));
    }
}
