package com.example.backend.entity;

/**
 * Vòng đời đề xuất thông báo: PENDING_APPROVAL ──[staff gửi]──► SENT
 *                                     └──[staff bỏ qua / hệ thống huỷ vì hết điều kiện]──► DISMISSED
 * Khớp CHECK product_notices_status_chk.
 */
public enum NoticeStatus { PENDING_APPROVAL, SENT, DISMISSED }
