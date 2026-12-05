package com.example.backend.dto.crm;

import java.util.List;

public record CampaignDetail(CampaignResponse campaign, List<CampaignRecipientRow> recipients) {}
