package com.example.backend.dto.crm;

import jakarta.validation.constraints.Size;

/** message: lời nhắn staff thêm vào email (gửi) hoặc lý do (bỏ qua). Có thể để trống. */
public record NoticeDecisionRequest(@Size(max = 1000) String message) {}
