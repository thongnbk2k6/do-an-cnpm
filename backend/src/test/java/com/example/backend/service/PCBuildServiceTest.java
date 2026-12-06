package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.backend.repository.BuildItemRepository;
import com.example.backend.repository.PCBuildRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.CustomerRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PCBuildServiceTest {
    @Test
    void rejectsBuildNotOwnedByUserWithoutReadingItems() {
        PCBuildRepository builds = mock(PCBuildRepository.class);
        BuildItemRepository items = mock(BuildItemRepository.class);
        PCBuildService service = new PCBuildService(builds, items, mock(CustomerRepository.class),
                mock(ProductRepository.class), mock(CompatibilityService.class), mock(CartService.class),
                new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)));
        UUID userId = UUID.randomUUID();
        UUID buildId = UUID.randomUUID();
        when(builds.findByIdAndCustomerId(buildId, userId)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.get(userId, buildId));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(items);
    }
}
