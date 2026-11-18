package com.example.backend.controller;
import com.example.backend.dto.product.*;
import com.example.backend.service.ProductService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }

    @GetMapping("/products")
    public ProductPageResponse list(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category, @RequestParam(required = false) String brand,
            @RequestParam(required = false) Long minPrice, @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) Boolean inStock, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(defaultValue = "name,asc") String sort) {
        return service.list(keyword, category, brand, minPrice, maxPrice, inStock, page, size, sort);
    }
    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable UUID id) { return service.get(id); }
    @PostMapping("/admin/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) { return service.create(request); }
    @PatchMapping("/admin/products/{id}")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) { return service.update(id, request); }
    @PatchMapping("/admin/products/{id}/status")
    public ProductResponse status(@PathVariable UUID id, @Valid @RequestBody ProductStatusRequest request) { return service.setStatus(id, request.active()); }
    @DeleteMapping("/admin/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { service.delete(id); }
}
