package com.example.backend.dto.crm;

import jakarta.validation.constraints.NotNull;

public record MarketingPreferenceRequest(@NotNull Boolean marketingOptIn) {}
