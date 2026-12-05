package com.example.backend.dto.crm;

import java.time.Instant;
import java.util.UUID;

public record WatchStatus(UUID productId, boolean watching, Instant watchedAt) {}
