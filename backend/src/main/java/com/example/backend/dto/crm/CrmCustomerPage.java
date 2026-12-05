package com.example.backend.dto.crm;

import java.util.List;

public record CrmCustomerPage(List<CrmCustomerRow> content, int page, int size, long totalElements, int totalPages) {}
