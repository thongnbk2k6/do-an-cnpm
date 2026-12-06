package com.example.backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Bật các job @Scheduled (gửi email, hết hạn SePay, tự hoàn tất đơn, CRM, marketing).
 * Khi chạy nhiều bản backend sau load balancer, chỉ một bản đặt app.jobs.enabled=true
 * để job không chạy trùng; các bản còn lại chỉ phục vụ request.
 * Mặc định (không đặt biến) là bật, nên chạy một bản từ IDE vẫn như cũ.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
