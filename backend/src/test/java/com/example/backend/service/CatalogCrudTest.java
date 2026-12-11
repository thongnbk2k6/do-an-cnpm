package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.backend.dto.category.UpdateCategoryRequest;
import com.example.backend.entity.Category;
import com.example.backend.entity.Product;
import com.example.backend.repository.CategoryRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.SpecDefinitionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class CatalogCrudTest {
    @Test
    void renameKeepsCategoryCode() {
        CategoryRepository categories = mock(CategoryRepository.class);
        UUID id = UUID.randomUUID();
        Category category = new Category(id, "CPU", "Old name");
        when(categories.findById(id)).thenReturn(Optional.of(category));

        var result = new CategoryService(categories, mock(AuditService.class)).update(id, new UpdateCategoryRequest("  New name  "));

        assertEquals("CPU", result.code());
        assertEquals("New name", result.name());
    }

    @Test
    void refusesToDeleteCategoryWithProducts() {
        CategoryRepository categories = mock(CategoryRepository.class);
        UUID id = UUID.randomUUID();
        when(categories.findById(id)).thenReturn(Optional.of(new Category(id, "CPU", "CPU")));
        doThrow(new DataIntegrityViolationException("foreign key")).when(categories).flush();

        var error = assertThrows(ResponseStatusException.class, () -> new CategoryService(categories, mock(AuditService.class)).delete(id));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void refusesToDeleteProductWithReferences() {
        ProductRepository products = mock(ProductRepository.class);
        UUID id = UUID.randomUUID();
        when(products.findForUpdate(id)).thenReturn(Optional.of(mock(Product.class)));
        doThrow(new DataIntegrityViolationException("foreign key")).when(products).flush();

        var error = assertThrows(ResponseStatusException.class,
                () -> new ProductService(products, mock(CategoryRepository.class), mock(SpecDefinitionRepository.class),
                        mock(org.springframework.context.ApplicationEventPublisher.class), mock(PricingService.class),
                        java.time.Clock.systemUTC(), mock(AuditService.class)).delete(id));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }
}
