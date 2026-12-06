package com.example.backend.dto.flashsale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FlashSaleDraft(
        @NotBlank @Size(max = 120) String name, @NotNull Instant startsAt, @NotNull Instant endsAt,
        @Size(max = 40) String badgeText, @Size(max = 160) String bannerTitle,
        @Size(max = 300) String bannerSubtitle, @Size(max = 2048) String bannerImageUrl,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String themeColor,
        @NotNull List<@NotNull @Valid Item> items) {
    public record Item(@NotNull UUID productId, @Positive long salePrice, @Positive int quota,
                       @Positive int perCustomerLimit) {}
}
